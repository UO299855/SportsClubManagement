package ips.clubmanagement.model.service.reservation.auditing.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;
import ips.clubmanagement.model.entity.reservation.auditing.CancellationInfo;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FindDuring implements Command<List<BaseReservation>> {

    private final LocalDate start;
    private final LocalDate end;

    public FindDuring(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<BaseReservation> execute(Connection conn) throws PersistenceException, BusinessException {
        if (start == null || end == null || end.isBefore(start)) {
            throw new BusinessException("El intervalo de auditoría no es válido.");
        }

        ReservationGateway reservations = Factories.persistence.createReservationGateway();
        ReservationCancellationGateway cancellations =
                Factories.persistence.createReservationCancellationGateway();

        Map<Integer, ReservationGateway.ReservationDto> reservationsById = new LinkedHashMap<>();
        for (ReservationGateway.ReservationDto reservation : reservations.findInInterval(start, end, conn)) {
            reservationsById.putIfAbsent(reservation.id(), reservation);
        }

        List<BaseReservation> result = new ArrayList<>();
        for (ReservationGateway.ReservationDto reservation : reservationsById.values()) {
            List<ReservationCancellationGateway.CancellationDto> cancellationRows =
                    cancellations.findByReservation(reservation.id(), conn);
            if (cancellationRows.isEmpty()) {
                continue;
            }

            ReservationGateway.CancellationReservationDto reservationDetails =
                    reservations.findForCancellation(reservation.id(), conn).orElse(null);
            int organizerId = reservationDetails == null || reservationDetails.organizerMemberId() == null
                    ? 0 : reservationDetails.organizerMemberId();

            List<Integer> participantIds = reservations.findParticipants(reservation.id(), conn)
                    .stream()
                    .map(ReservationGateway.ParticipantDto::memberId)
                    .toList();

            List<CancellationInfo> cancellationInfo = cancellationRows.stream()
                    .map(this::toCancellationInfo)
                    .sorted(Comparator.comparing(CancellationInfo::updatedAt))
                    .toList();

            result.add(new BaseReservation(
                    reservation.id(),
                    organizerId,
                    participantIds,
                    null,
                    reservation.start(),
                    reservation.start().plusHours(reservation.durationHours()),
                    cancellationInfo
            ));
        }

        return result.stream()
                .sorted(Comparator.comparing(BaseReservation::reservationStart)
                        .thenComparing(BaseReservation::reservationId))
                .toList();
    }

    private CancellationInfo toCancellationInfo(
            ReservationCancellationGateway.CancellationDto cancellation) {
        ReservationService.CancellationStatus status =
                ReservationService.CancellationStatus.valueOf(cancellation.status());
        return new CancellationInfo(
                cancellation.memberId(),
                status,
                cancellation.reason(),
                "VOLUNTARY".equals(cancellation.reason()),
                cancellation.resolvedAt() == null
                        ? cancellation.requestedAt() : cancellation.resolvedAt()
        );
    }
}
