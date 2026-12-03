package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway.MemberReservationRowDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.MemberReservationSummary;

public class FindMemberReservationSummaries
        implements Command<List<MemberReservationSummary>> {

    private final int memberId;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    public FindMemberReservationSummaries(int memberId) {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Invalid member id");
        }
        this.memberId = memberId;
    }

    @Override
    public List<MemberReservationSummary> execute(Connection conn)
            throws PersistenceException {

        new ResolvePendingCancellations().execute(conn);
        List<MemberReservationRowDto> rows =
                reservations.findMemberReservationRows(memberId, conn);

        // Una reserva grupal devuelve una fila por participante.
        Map<Integer, List<MemberReservationRowDto>> byReservation =
                new LinkedHashMap<>();

        for (MemberReservationRowDto row : rows) {
            byReservation.computeIfAbsent(row.id(), id -> new ArrayList<>())
                    .add(row);
        }

        List<MemberReservationSummary> result = new ArrayList<>();

        for (List<MemberReservationRowDto> participants : byReservation.values()) {
            MemberReservationRowDto first = participants.get(0);
            List<String> names = participants.stream()
                    .map(row -> row.participantName() + " (#"
                            + row.participantMemberId() + ")")
                    .toList();

            result.add(new MemberReservationSummary(
                    first.id(),
                    first.facilityName(),
                    first.facilityType(),
                    first.start(),
                    first.durationHours(),
                    first.organizerMemberId(),
                    first.organizerName(),
                    names
            ));
        }

        return List.copyOf(result);
    }
}
