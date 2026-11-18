package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationOverview;

import java.sql.Connection;
import java.util.Set;
import java.util.stream.Collectors;

public class FindMemberCancellationOverview implements Command<CancellationOverview> {

    private final int memberId;
    private final ReservationCancellationGateway cancellations =
            Factories.persistence.createReservationCancellationGateway();

    public FindMemberCancellationOverview(int memberId) {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Invalid member id");
        }
        this.memberId = memberId;
    }

    @Override
    public CancellationOverview execute(Connection conn) throws PersistenceException {
        var history = cancellations.findByMember(memberId, conn);
        Set<Integer> pending = history.stream()
                .filter(c -> "VOLUNTARY".equals(c.reason()))
                .filter(c -> "REQUESTED".equals(c.status()))
                .map(ReservationCancellationGateway.CancellationDto::reservationId)
                .collect(Collectors.toUnmodifiableSet());

        return new CancellationOverview(pending, CancellationBlockPolicy.blockedUntil(history));
    }
}
