package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.rental.commands.CancelRentalsForFacilityPeriod;
import ips.clubmanagement.model.service.reservation.impl.commands.ForceCancelReservations;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CancelRepairActivities(int repairOrderId, int facilityId, LocalDateTime start, LocalDateTime end)
        implements Command<Void> {

    @Override
    public Void execute(Connection conn) {
        new ForceCancelReservations(facilityId, start, end, repairOrderId).execute(conn);
        new CancelRentalsForFacilityPeriod(facilityId, start, end,
                RentalCancellationReason.OBRA, repairOrderId).execute(conn);
        var courses = Factories.persistence.createCourseGateway();
        LocalDateTime now = LocalDateTime.now();
        LocalDate firstDate = start.toLocalDate().isAfter(now.toLocalDate()) ? start.toLocalDate() : now.toLocalDate();
        if (firstDate.isAfter(end.toLocalDate())) {
            return null;
        }
        for (CourseDto course : courses.findByFacilityInDates(facilityId, firstDate, end.toLocalDate(), conn)) {
            LocalDate first = course.startDate().isAfter(firstDate) ? course.startDate() : firstDate;
            LocalDate last = course.endDate().isBefore(end.toLocalDate()) ? course.endDate() : end.toLocalDate();
            for (LocalDate date = first; !date.isAfter(last); date = date.plusDays(1)) {
                LocalDateTime sessionStart = date.atTime(course.startTime());
                LocalDateTime sessionEnd = date.atTime(course.endTime());
                if (runsOn(course, date.getDayOfWeek()) && sessionStart.isBefore(end)
                        && sessionEnd.isAfter(start) && sessionEnd.isAfter(now)) {
                    courses.cancelSession(course.id(), date, repairOrderId, conn);
                }
            }
        }
        return null;
    }

    private boolean runsOn(CourseDto course, DayOfWeek day) {
        return switch (day) {
            case MONDAY -> course.monday();
            case TUESDAY -> course.tuesday();
            case WEDNESDAY -> course.wednesday();
            case THURSDAY -> course.thursday();
            case FRIDAY -> course.friday();
            case SATURDAY -> course.saturday();
            case SUNDAY -> false;
        };
    }
}
