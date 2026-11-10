package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class CheckReservationCooldown implements Command<Boolean> {

    private static final int WINDOW_HOURS = 24;
    private static final int MAX_RESERVED_HOURS = 2;

    private final int facilityId;
    private final LocalDateTime start;
    private final int durationHours;
    private final List<Integer> memberIds;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    public CheckReservationCooldown(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds) {

        if (facilityId <= 0 || start == null || durationHours <= 0
                || memberIds == null || memberIds.isEmpty()
                || memberIds.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(memberIds).size() != memberIds.size()) {
            throw new IllegalArgumentException("Invalid reservation data");
        }

        this.facilityId = facilityId;
        this.start = start;
        this.durationHours = durationHours;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {

        if (durationHours > MAX_RESERVED_HOURS) {
            return false;
        }

        var facility = facilities.findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException("Facility does not exist"));

        // Include all installations of the same type
        Map<Integer, String> typesByFacility = facilities.findAll(conn).stream()
                .collect(Collectors.toMap(
                        FacilityGateway.FacilityDto::id,
                        FacilityGateway.FacilityDto::type
                ));

        for (Integer memberId : memberIds) {

            List<Booking> bookings = new ArrayList<>();
            bookings.add(new Booking(start, durationHours));

            for (var reservation : reservations.findByMemberId(memberId, conn)) {

                if (!Objects.equals(
                        facility.type(), typesByFacility.get(reservation.facilityId()))) {
                    continue;
                }

                // A member cannot occupy two facilities of the same type at once
                LocalDateTime previousEnd = reservation.start()
                        .plusHours(reservation.durationHours());
                LocalDateTime requestedEnd = start.plusHours(durationHours);

                if (start.isBefore(previousEnd)
                        && reservation.start().isBefore(requestedEnd)) {
                    return false;
                }

                // Include both past and future reservations
                if (!reservation.start().isAfter(start.minusHours(WINDOW_HOURS))
                        || !reservation.start().isBefore(
                        start.plusHours(WINDOW_HOURS))) {
                    continue;
                }

                bookings.add(new Booking(
                        reservation.start(), reservation.durationHours()));
            }

            if (exceedsTwoHoursInAnyWindow(bookings, start)) {
                return false;
            }
        }

        return true;
    }

    private static boolean exceedsTwoHoursInAnyWindow(
            List<Booking> bookings,
            LocalDateTime requestedStart) {

        // Count the full duration of bookings whose start lies in a
        // sliding 24-hour window containing the new reservation's start
        for (Booking candidate : bookings) {

            LocalDateTime windowStart = candidate.start();
            LocalDateTime windowEnd = windowStart.plusHours(WINDOW_HOURS);

            if (requestedStart.isBefore(windowStart)
                    || !requestedStart.isBefore(windowEnd)) {
                continue;
            }

            int totalHours = 0;

            for (Booking booking : bookings) {
                if (!booking.start().isBefore(windowStart)
                        && booking.start().isBefore(windowEnd)) {
                    totalHours += booking.durationHours();
                }
            }

            if (totalHours > MAX_RESERVED_HOURS) {
                return true;
            }
        }

        return false;
    }

    private record Booking(LocalDateTime start, int durationHours) { }
}
