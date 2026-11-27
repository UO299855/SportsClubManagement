package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationReason;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationResult;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

public class ForceCancelReservations implements Command<ForcedCancellationResult> {

    private final Integer reservationId;
    private final Integer facilityId;
    private final LocalDateTime from;
    private final LocalDateTime to;
    private final ForcedCancellationReason reason;
    private final Integer repairOrderId;
    private final Integer facilityRentalId;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();
    private final ReservationCancellationGateway cancellations =
            Factories.persistence.createReservationCancellationGateway();
    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    public ForceCancelReservations(int reservationId, ForcedCancellationReason reason) {
        if (reservationId <= 0 || reason == null) {
            throw new IllegalArgumentException("Invalid cancellation parameters");
        }
        this.reservationId = reservationId;
        this.facilityId = null;
        this.from = null;
        this.to = null;
        this.reason = reason;
        this.repairOrderId = null;
        this.facilityRentalId = null;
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
        this.repairOrderId = null;
        this.facilityRentalId = null;
    }

    public ForceCancelReservations(int facilityId, LocalDateTime from, LocalDateTime to, int repairOrderId) {
        if (facilityId <= 0 || from == null || to == null || !from.isBefore(to) || repairOrderId <= 0) {
            throw new IllegalArgumentException("Invalid cancellation parameters");
        }
        this.reservationId = null;
        this.facilityId = facilityId;
        this.from = from;
        this.to = to;
        this.reason = ForcedCancellationReason.MAINTENANCE;
        this.repairOrderId = repairOrderId;
        this.facilityRentalId = null;
    }

    /**
     * Cancela las reservas de socios afectadas por un alquiler a terceros y
     * enlaza cada compensación con el alquiler que la origina.
     */
    public ForceCancelReservations(int facilityId, LocalDateTime from, LocalDateTime to,
                                   ForcedCancellationReason reason, int facilityRentalId) {
        if (facilityId <= 0 || from == null || to == null || !from.isBefore(to)
                || reason != ForcedCancellationReason.THIRD_PARTY || facilityRentalId <= 0) {
            throw new IllegalArgumentException("Invalid cancellation parameters");
        }
        this.reservationId = null;
        this.facilityId = facilityId;
        this.from = from;
        this.to = to;
        this.reason = reason;
        this.repairOrderId = null;
        this.facilityRentalId = facilityRentalId;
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
            LocalDateTime now = LocalDateTime.now();
            if (repairOrderId != null && !target.start().plusHours(target.durationHours()).isAfter(now)) {
                continue;
            }
            if (repairOrderId == null && !target.start().isAfter(now)) {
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

                int cancellationId;
                if (repairOrderId != null) {
                    cancellationId = cancellations.addCompletedForRepair(id, member, repairOrderId, conn);
                } else if (facilityRentalId != null) {
                    cancellationId = cancellations.addCompletedForThirdPartyRental(
                            id, member, facilityRentalId, conn);
                } else {
                    cancellationId = cancellations.addCompletedForced(id, member, reason.name(), conn);
                }
                if (vouchers.addCompensation(cancellationId, source.voucherId(), conn) != 1) {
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
