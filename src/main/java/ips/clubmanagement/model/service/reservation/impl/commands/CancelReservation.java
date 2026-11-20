package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationResult;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationStatus;

import java.sql.Connection;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CancelReservation implements Command<CancellationResult> {

    private final int reservationId;
    private final int memberId;
    private final Clock clock;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();
    private final ReservationCancellationGateway cancellations =
            Factories.persistence.createReservationCancellationGateway();
    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    public CancelReservation(int reservationId, int memberId) {
        this(reservationId, memberId, Clock.systemDefaultZone());
    }

    CancelReservation(int reservationId, int memberId, Clock clock) {
        this.clock = clock;
        if (reservationId <= 0 || memberId <= 0) {
            throw new IllegalArgumentException("Invalid reservation or member id");
        }
        this.reservationId = reservationId;
        this.memberId = memberId;
    }

    @Override
    public CancellationResult execute(Connection conn) throws PersistenceException {
        var reservation = reservations.findForCancellation(reservationId, conn)
                .orElseThrow(() -> new BusinessException("La reserva no existe"));

        List<Integer> beforeLock = participantIds(conn);
        if (!beforeLock.contains(memberId)) {
            throw new BusinessException("No participas en esta reserva");
        }

        reservations.lockForBooking(reservation.facilityId(), beforeLock, conn);
        List<Integer> participants = participantIds(conn);
        if (!participants.contains(memberId)) {
            throw new BusinessException("Ya no participas en esta reserva");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        if (!CancellationStatus.withinDeadline(reservation.start(), now)) {
            throw new BusinessException("Debes cancelar con al menos una hora de antelación");
        }

        var pending = cancellations.findPending(reservationId, memberId, conn);
        if (pending.isPresent()) {
            throw new BusinessException("Ya has solicitado la cancelación de esta reserva.");
        }
        LocalDateTime blockedUntil = CancellationBlockPolicy.blockedUntil(
                cancellations.findByMember(memberId, conn));
        if (blockedUntil != null && now.isBefore(blockedUntil)) {
            throw new BusinessException("No puedes cancelar reservas hasta " + blockedUntil);
        }
        cancellations.addVoluntaryRequest(reservationId, memberId, now, conn);

        Map<Integer, ReservationCancellationGateway.CancellationDto> pendingByMember =
                cancellations.findByReservation(reservationId, conn).stream()
                        .filter(c -> "REQUESTED".equals(c.status()))
                        .filter(c -> "VOLUNTARY".equals(c.reason()))
                        .collect(Collectors.toMap(
                                ReservationCancellationGateway.CancellationDto::memberId,
                                Function.identity(),
                                (a, b) -> a.id() > b.id() ? a : b
                        ));

        int minimum = CheckReservationParticipants.minimumParticipants(reservation.facilityType());
        if (pendingByMember.size() == 1 && participants.size() - 1 >= minimum) {
            int refunded = complete(memberId, pendingByMember.get(memberId),
                    reservation.start(), conn);
            return new CancellationResult(CancellationStatus.COMPLETED, 1, refunded);
        }

        if (!participants.stream().allMatch(pendingByMember::containsKey)) {
            return new CancellationResult(CancellationStatus.REQUESTED, 0, 0);
        }

        int refunded = 0;
        for (int participant : participants) {
            refunded += complete(participant, pendingByMember.get(participant),
                    reservation.start(), conn);
        }
        return new CancellationResult(CancellationStatus.COMPLETED,
                participants.size(), refunded);
    }

    private List<Integer> participantIds(Connection conn) throws PersistenceException {
        return reservations.findParticipants(reservationId, conn).stream()
                .map(ReservationGateway.ParticipantDto::memberId)
                .toList();
    }

    private int complete(int participant,
                         ReservationCancellationGateway.CancellationDto request,
                         LocalDateTime start, Connection conn) throws PersistenceException {
        if (request == null) {
            throw new BusinessException("Falta la solicitud de cancelación");
        }
        int refund = 0;
        if (start.isAfter(request.requestedAt().plusHours(12))) {
            if (vouchers.refundReservationUse(reservationId, participant, conn) != 1) {
                throw new BusinessException(
                        "No se puede identificar el uso de bono para devolverlo");
            }
            refund = 1;
        }
        if (reservations.removeMember(reservationId, participant, conn) != 1) {
            throw new BusinessException("No se ha podido cancelar la participación");
        }
        if (cancellations.complete(request.id(), conn) != 1) {
            throw new BusinessException("No se ha podido completar la cancelación");
        }
        return refund;
    }

}
