package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class IsTimeSlotFree implements Command<Boolean> {

    private final int facilityId;
    private final LocalDateTime start;
    private final int durationHours;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    public IsTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours) {

        if (facilityId <= 0 || start == null || durationHours <= 0) {
            throw new IllegalArgumentException("Invalid reservation data");
        }

        this.facilityId = facilityId;
        this.start = start;
        this.durationHours = durationHours;
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {

        var facility = facilities.findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException(
                        "Facility does not exist"));

        LocalDateTime end = start.plusHours(durationHours);
        if (Factories.persistence.createRepairOrderGateway()
                .hasOverlappingForFacility(facilityId, start, end, conn)) {
            return false;
        }
        if (Factories.persistence.createFacilityRentalGateway()
                .hasActiveOverlap(facilityId, start, end, conn)) {
            return false;
        }
        boolean group = "PADEL".equals(facility.type())
                || "FOOTBALL".equals(facility.type());

        if (facility.capacity() == null || facility.capacity() <= 0) {
            return false;
        }

        var courseGateway = Factories.persistence.createCourseGateway();
        var courses = courseGateway.findOverlapping(
                facilityId, start.toLocalDate(), end.toLocalDate(),
                start.toLocalTime(), end.toLocalTime(), conn);
        if (courses.stream().anyMatch(course -> course.runsOn(start.getDayOfWeek())
                && !courseGateway.isSessionCancelled(course.id(), start.toLocalDate(), conn))) {
            return false;
        }

        // Group bookings always require exclusive use
        // Individual bookings can overlap until capacity is reached
        Map<LocalDateTime, Integer> occupancyChanges = new TreeMap<>();

        for (var reservation : reservations.findByFacilityId(facilityId, conn)) {

            LocalDateTime previousStart = reservation.start();
            LocalDateTime previousEnd =
                    previousStart.plusHours(reservation.durationHours());

            if (!start.isBefore(previousEnd) || !previousStart.isBefore(end)) {
                continue;
            }

            if (group) {
                return false;
            }

            LocalDateTime overlapStart =
                    start.isAfter(previousStart) ? start : previousStart;
            LocalDateTime overlapEnd =
                    end.isBefore(previousEnd) ? end : previousEnd;

            // Each returned row represents one booked participant
            occupancyChanges.merge(overlapStart, 1, Integer::sum);
            occupancyChanges.merge(overlapEnd, -1, Integer::sum);
        }

        int occupancy = 0;

        for (var change : occupancyChanges.entrySet()) {
            occupancy += change.getValue();

            if (occupancy >= facility.capacity()) {
                return false;
            }
        }

        return true;
    }
}
