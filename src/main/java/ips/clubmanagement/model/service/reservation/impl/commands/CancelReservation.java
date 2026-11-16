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
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class CancelReservation implements Command<CancellationResult> {

    private final int reservationId;
    private final int memberId;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();
    private final ReservationCancellationGateway cancellations =
            Factories.persistence.createReservationCancellationGateway();
    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    public CancelReservation(int reservationId, int memberId) {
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

        LocalDateTime now = LocalDateTime.now();
        if (reservation.start().isBefore(now.plusHours(1))) {
            throw new BusinessException("Debes cancelar con al menos una hora de antelacion");
        }

        var pending = cancellations.findPending(reservationId, memberId, conn);
        if (pending.isEmpty()) {
            LocalDateTime blockedUntil = blockedUntil(memberId, conn);
            if (blockedUntil != null && now.isBefore(blockedUntil)) {
                throw new BusinessException("No puedes cancelar reservas hasta " + blockedUntil);
            }
            cancellations.addVoluntaryRequest(reservationId, memberId, conn);
        }

        Map<Integer, ReservationCancellationGateway.CancellationDto> pendingByMember =
                cancellations.findByReservation(reservationId, conn).stream()
                        .filter(c -> "REQUESTED".equals(c.status()))
                        .filter(c -> "VOLUNTARY".equals(c.reason()))
                        .collect(Collectors.toMap(
                                ReservationCancellationGateway.CancellationDto::memberId,
                                Function.identity(),
                                (a, b) -> a.id() > b.id() ? a : b
                        ));

        int minimum = minimumParticipants(reservation.facilityId(), conn);
        if (participants.size() - 1 >= minimum) {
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

    private int minimumParticipants(int facilityId, Connection conn)
            throws PersistenceException {
        var facility = Factories.persistence.createFacilityGateway()
                .findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException("La instalacion no existe"));
        return switch (facility.type()) {
            case "POOL", "GYM" -> 1;
            case "PADEL" -> 2;
            case "FOOTBALL" -> 14;
            default -> throw new BusinessException(
                    "No hay reglas de participantes para " + facility.type());
        };
    }

    private int complete(int participant,
                         ReservationCancellationGateway.CancellationDto request,
                         LocalDateTime start, Connection conn) throws PersistenceException {
        if (request == null) {
            throw new BusinessException("Falta la solicitud de cancelacion");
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
            throw new BusinessException("No se ha podido cancelar la participacion");
        }
        if (cancellations.complete(request.id(), conn) != 1) {
            throw new BusinessException("No se ha podido completar la cancelacion");
        }
        return refund;
    }

    private LocalDateTime blockedUntil(int member, Connection conn)
            throws PersistenceException {
        List<LocalDateTime> completed = new ArrayList<>();
        for (var item : cancellations.findByMember(member, conn)) {
            if ("VOLUNTARY".equals(item.reason())
                    && "COMPLETED".equals(item.status())
                    && item.resolvedAt() != null) {
                completed.add(item.resolvedAt());
            }
        }
        completed.sort(Comparator.naturalOrder());
        LocalDateTime until = null;
        for (int i = 2; i < completed.size(); i++) {
            LocalDateTime first = completed.get(i - 2);
            LocalDateTime third = completed.get(i);
            if (!third.isAfter(first.plusDays(7))) {
                LocalDateTime candidate = third.plusDays(7);
                if (until == null || candidate.isAfter(until)) {
                    until = candidate;
                }
            }
        }
        return until;
    }
}
