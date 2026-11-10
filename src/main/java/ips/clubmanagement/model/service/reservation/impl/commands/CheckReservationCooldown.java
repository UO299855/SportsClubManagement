package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

public class CheckReservationCooldown implements Command<Boolean> {

    private final int facilityId;
    private final LocalDateTime start;
    private final List<Integer> memberIds;

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    public CheckReservationCooldown(
            int facilityId,
            LocalDateTime start,
            List<Integer> memberIds) {

        if (facilityId <= 0 || start == null
                || memberIds == null || memberIds.isEmpty()
                || memberIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Invalid reservation data");
        }

        this.facilityId = facilityId;
        this.start = start;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {

        // Check the last 24 hours for each participant
        for (Integer memberId : memberIds) {

            for (var reservation : reservations.findByMemberId(memberId, conn)) {

                // Only reservations of the same facility count
                if (reservation.facilityId() != facilityId) {
                    continue;
                }

                if (isWithin24Hours(reservation.start(), start)) {
                    return false;
                }
            }
        }

        return true;
    }

    static boolean isWithin24Hours(
            LocalDateTime previousStart,
            LocalDateTime requestedStart) {

        // Also check an existing reservation in the future
        return requestedStart.isBefore(previousStart.plusHours(24))
                && previousStart.isBefore(requestedStart.plusHours(24));
    }
}
