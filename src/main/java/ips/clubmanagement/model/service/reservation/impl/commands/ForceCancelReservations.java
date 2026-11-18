package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationReason;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

public class ForceCancelReservations implements Command<ForcedCancellationResult> {

    private final Integer reservationId;
    private final Integer facilityId;
    private final LocalDateTime from;
    private final LocalDateTime to;
    private final ForcedCancellationReason reason;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();
    private final ReservationCancellationGateway cancellations =
            Factories.persistence.createReservationCancellationGateway();
    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();
    private final VoucherPurchaseGateway purchases =
            Factories.persistence.createVoucherPurchaseGateway();

    public ForceCancelReservations(int reservationId, ForcedCancellationReason reason) {
        if (reservationId <= 0 || reason == null) {
            throw new IllegalArgumentException("Invalid cancellation parameters");
        }
        this.reservationId = reservationId;
        this.facilityId = null;
        this.from = null;
        this.to = null;
        this.reason = reason;
    }

    public ForceCancelReservations(int facilityId, LocalDateTime from,
                                   LocalDateTime to, ForcedCancellationReason reason) {
        if (facilityId <= 0 || from == null || to == null
                || !from.isBefore(to) || reason == null) {
            throw new IllegalArgumentException("Invalid cancellation parameters");
        }
        this.reservationId = null;
        this.facilityId = facilityId;
        this.from = from;
        this.to = to;
        this.reason = reason;
    }

    @Override
    public ForcedCancellationResult execute(Connection conn) throws PersistenceException {
        List<Integer> ids;
        if (reservationId != null) {
            ids = List.of(reservationId);
        } else {
            ids = reservations.findOverlappingActiveReservations(
                    facilityId, from, to, conn).stream()
                    .map(ReservationGateway.ReservationIdDto::id).toList();
        }

        int cancelled = 0;
        int refunded = 0;
        int awarded = 0;

        for (Integer id : ids) {
            var target = reservations.findForCancellation(id, conn)
                    .orElseThrow(() -> new BusinessException("La reserva no existe: " + id));

            if (facilityId != null && target.facilityId() != facilityId) {
                throw new BusinessException("La reserva pertenece a otra instalacion");
            }
            if (!target.start().isAfter(LocalDateTime.now())) {
                if (reservationId != null) {
                    throw new BusinessException("La reserva ya ha comenzado");
                }
                continue;
            }

            List<Integer> beforeLock = participantIds(id, conn);
            if (beforeLock.isEmpty()) {
                continue;
            }
            reservations.lockForBooking(target.facilityId(), beforeLock, conn);
            List<Integer> participants = participantIds(id, conn);

            // Todas las operaciones de cada reserva comparten la misma transaccion.
            for (int member : participants) {
                var source = vouchers.findReservationVoucher(id, member, conn)
                        .orElseThrow(() -> new BusinessException(
                                "La reserva no tiene identificado el bono del socio " + member));

                if (vouchers.refundReservationUse(id, member, conn) != 1) {
                    throw new BusinessException("No se ha podido devolver el bono");
                }

                cancellations.findPending(id, member, conn).ifPresent(pending -> {
                    try {
                        if (cancellations.expire(pending.id(), conn) != 1) {
                            throw new BusinessException("No se pudo cerrar la solicitud pendiente");
                        }
                    } catch (PersistenceException e) {
                        throw new BusinessException(e);
                    }
                });

                int cancellationId = cancellations.addCompletedForced(
                        id, member, reason.name(), conn);
                int purchaseId = purchases.addCompensationPurchase(member, conn);
                int bonusId = vouchers.add(
                        purchaseId, source.voucherTypeId(), BigDecimal.ZERO, conn);
                if (vouchers.addCompensation(cancellationId, bonusId, conn) != 1) {
                    throw new BusinessException("No se pudo registrar la compensacion");
                }
                if (reservations.removeMember(id, member, conn) != 1) {
                    throw new BusinessException("No se pudo cancelar la participacion");
                }
                cancelled++;
                refunded++;
                awarded++;
            }
        }
        return new ForcedCancellationResult(cancelled, refunded, awarded);
    }

    private List<Integer> participantIds(int id, Connection conn)
            throws PersistenceException {
        return reservations.findParticipants(id, conn).stream()
                .map(ReservationGateway.ParticipantDto::memberId)
                .toList();
    }
}
