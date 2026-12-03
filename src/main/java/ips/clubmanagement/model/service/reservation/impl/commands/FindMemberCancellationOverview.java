package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationOverview;

import java.sql.Connection;
import java.util.HashSet;
import java.util.Set;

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
        new ResolvePendingCancellations().execute(conn);
        var history = cancellations.findByMember(memberId, conn);
        Set<Integer> own = new HashSet<>();
        Set<Integer> others = new HashSet<>();
        for (var request : cancellations.findActiveRequestsForParticipant(memberId, conn)) {
            if (request.memberId() == memberId) {
                own.add(request.reservationId());
            } else {
                others.add(request.reservationId());
            }
        }
        return new CancellationOverview(Set.copyOf(own), Set.copyOf(others),
                CancellationBlockPolicy.blockedUntil(history));
    }
}
