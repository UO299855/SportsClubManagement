package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.service.ClubOpeningHours;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

final class LeaveRequestRules {

    private static final EmployeeGateway EMPLOYEES =
            Factories.persistence.createEmployeeGateway();

    private static final FacilityGateway FACILITIES =
            Factories.persistence.createFacilityGateway();

    private static final LeaveRequestGateway REQUESTS =
            Factories.persistence.createLeaveRequestGateway();

    private static final ScheduleGateway SCHEDULES =
            Factories.persistence.createScheduleGateway();

    private LeaveRequestRules() {
    }

    static void validateAnnualBalance(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            LeaveType type,
            Connection conn) {

        EmployeeGateway.EmployeeDto employee = EMPLOYEES.findById(
                employeeId, conn
        ).orElseThrow(() -> new BusinessException(
                "No se ha encontrado el empleado"));

        int annualLimit = type == LeaveType.VACATION
                ? employee.vacationDays()
                : employee.personalLeaveDays();

        List<LeaveRequestDto> requests =
                REQUESTS.findByEmployeeId(employeeId, conn);

        List<ScheduleGateway.ScheduleDto> schedules =
                SCHEDULES.findByEmployeeId(employeeId, conn);

        int totalRequestedDays = countWorkingDays(
                employeeId, startDate, endDate, schedules);

        if (totalRequestedDays == 0) {
            throw new BusinessException(
                    "El periodo no contiene días de trabajo del empleado");
        }

        LocalDate periodStart = getPeriodStart(startDate);

        while (!periodStart.isAfter(endDate)) {
            LocalDate periodEnd = periodStart
                    .plusYears(1)
                    .minusDays(1);

            LocalDate from = later(startDate, periodStart);
            LocalDate to = earlier(endDate, periodEnd);

            int requestedDays = countWorkingDays(
                    employeeId, from, to, schedules);

            int committedDays = 0;

            for (LeaveRequestDto request : requests) {
                if (!type.name().equals(request.type())
                        || !isCommitted(request.status())) {
                    continue;
                }

                LocalDate requestFrom = later(
                        request.startDate(), periodStart);

                LocalDate requestTo = earlier(
                        request.endDate(), periodEnd);

                if (requestTo.isBefore(requestFrom)) {
                    continue;
                }

                committedDays += countWorkingDays(
                        employeeId,
                        requestFrom,
                        requestTo,
                        schedules);
            }

            if (committedDays + requestedDays > annualLimit) {
                throw new BusinessException(
                        "Se supera el límite anual de "
                                + (type == LeaveType.VACATION
                                ? "vacaciones"
                                : "permisos personales")
                                + " para el periodo comprendido entre "
                                + periodStart + " y " + periodEnd);
            }

            periodStart = periodStart.plusYears(1);
        }
    }

    static void validateTeamCoverage(
            int employeeId,
            int teamId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn) {

        if (FACILITIES.findByTeamId(teamId, conn).isEmpty()) {
            return;
        }
        List<EmployeeGateway.EmployeeDto> employees =
                EMPLOYEES.findByTeamId(teamId, conn);

        List<LeaveRequestDto> requests =
                REQUESTS.findByTeamIdAndDateRange(
                        teamId, startDate, endDate, conn);

        List<ScheduleGateway.ScheduleDto> schedules =
                SCHEDULES.findAll(conn);

        for (LocalDate date = startDate;
             !date.isAfter(endDate);
             date = date.plusDays(1)) {
            if (!ClubOpeningHours.isOpenDay(date.getDayOfWeek())) {
                continue;
            }
            List<Interval> intervals = new ArrayList<>();
            for (EmployeeGateway.EmployeeDto employee : employees) {
                if (Objects.equals(employee.id(), employeeId)
                        || !Boolean.TRUE.equals(employee.isActive())
                        || isOnLeave(employee.id(), date, requests)) {
                    continue;
                }
                ScheduleGateway.ScheduleDto schedule = findSchedule(employee.id(), date, schedules);
                if (schedule == null) {
                    continue;
                }
                LocalTime shiftStart = startTime(
                        schedule, date.getDayOfWeek());
                if (shiftStart == null) {
                    continue;
                }
                LocalTime shiftEnd = shiftStart.plusHours(
                        shiftDuration(schedule.shiftType()));

                LocalTime intervalStart = later(
                        shiftStart, ClubOpeningHours.OPENING_TIME);

                LocalTime intervalEnd = earlier(
                        shiftEnd, ClubOpeningHours.CLOSING_TIME);

                if (intervalStart.isBefore(intervalEnd)) {
                    intervals.add(new Interval(
                            intervalStart, intervalEnd));
                }
            }

            if (!coversOpeningHours(intervals)) {
                throw new BusinessException(
                        "No se puede garantizar la cobertura del equipo el día "
                                + toLegibleDate(date));
            }
        }
    }

    private static String toLegibleDate(LocalDate date) {
        return date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private static LocalDate getPeriodStart(LocalDate date) {
        int year = date.getMonthValue() >= 2
                ? date.getYear()
                : date.getYear() - 1;

        return LocalDate.of(year, 2, 1);
    }

    private static int countWorkingDays(
            int employeeId,
            LocalDate from,
            LocalDate to,
            List<ScheduleGateway.ScheduleDto> schedules) {

        if (from.isAfter(to)) {
            return 0;
        }

        int workingDays = 0;

        for (LocalDate date = from;
             !date.isAfter(to);
             date = date.plusDays(1)) {

            ScheduleGateway.ScheduleDto schedule =
                    findSchedule(employeeId, date, schedules);

            if (schedule == null) {
                continue;
            }

            if (startTime(schedule, date.getDayOfWeek()) != null) {
                workingDays++;
            }
        }

        return workingDays;
    }

    private static ScheduleGateway.ScheduleDto findSchedule(
            int employeeId,
            LocalDate date,
            List<ScheduleGateway.ScheduleDto> schedules) {

        return schedules.stream()
                .filter(schedule ->
                        Objects.equals(schedule.employeeId(), employeeId))
                .filter(schedule ->
                        !date.isBefore(schedule.startDate()))
                .filter(schedule ->
                        schedule.endDate() == null
                                || !date.isAfter(schedule.endDate()))
                .max(Comparator.comparing(
                        ScheduleGateway.ScheduleDto::startDate))
                .orElse(null);
    }

    private static LocalTime startTime(
            ScheduleGateway.ScheduleDto schedule,
            DayOfWeek day) {

        return switch (day) {
            case MONDAY -> schedule.mondayStart();
            case TUESDAY -> schedule.tuesdayStart();
            case WEDNESDAY -> schedule.wednesdayStart();
            case THURSDAY -> schedule.thursdayStart();
            case FRIDAY -> schedule.fridayStart();
            case SATURDAY -> schedule.saturdayStart();
            case SUNDAY -> schedule.sundayStart();
        };
    }

    private static int shiftDuration(String shiftType) {
        if (shiftType == null) {
            throw new BusinessException(
                    "El tipo de turno no está definido");
        }

        try {
            return ShiftType.valueOf(shiftType).durationHours;
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    "El tipo de turno no es válido");
        }
    }

    private static boolean isOnLeave(
            int employeeId,
            LocalDate date,
            List<LeaveRequestDto> requests) {

        return requests.stream()
                .anyMatch(request ->
                        Objects.equals(request.employeeId(), employeeId)
                                && isCommitted(request.status())
                                && !date.isBefore(request.startDate())
                                && !date.isAfter(request.endDate()));
    }

    private static boolean isCommitted(String status) {
        return LeaveStatus.APPROVED.name().equals(status);
    }

    private static boolean coversOpeningHours(
            List<Interval> intervals) {

        intervals.sort(Comparator.comparing(Interval::start));

        LocalTime coveredUntil = ClubOpeningHours.OPENING_TIME;

        for (Interval interval : intervals) {
            if (interval.start().isAfter(coveredUntil)) {
                return false;
            }

            if (interval.end().isAfter(coveredUntil)) {
                coveredUntil = interval.end();
            }

            if (!coveredUntil.isBefore(ClubOpeningHours.CLOSING_TIME)) {
                return true;
            }
        }

        return false;
    }

    private static LocalDate later(
            LocalDate first, LocalDate second) {
        return first.isAfter(second) ? first : second;
    }

    private static LocalDate earlier(
            LocalDate first, LocalDate second) {
        return first.isBefore(second) ? first : second;
    }

    private static LocalTime later(
            LocalTime first, LocalTime second) {
        return first.isAfter(second) ? first : second;
    }

    private static LocalTime earlier(
            LocalTime first, LocalTime second) {
        return first.isBefore(second) ? first : second;
    }

    private record Interval(LocalTime start, LocalTime end) {
    }
}