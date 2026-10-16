package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.db.tdg.ScheduleGateway;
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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class LeaveRequestRules {

    private static final EmployeeGateway EMPLOYEES =
            Factories.persistence.createEmployeeGateway();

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
            Connection conn
    ) throws PersistenceException {
        EmployeeGateway.EmployeeDto employee =
                EMPLOYEES.findById(employeeId, conn)
                        .orElseThrow(() -> new BusinessException(
                                "No se ha encontrado el empleado"
                        ));

        int annualLimit = type == LeaveType.VACATION
                ? employee.vacationDays()
                : employee.personalLeaveDays();

        List<LeaveRequestDto> requests =
                REQUESTS.findByEmployeeId(employeeId, conn);

        List<ScheduleGateway.ScheduleDto> schedules =
                SCHEDULES.findByEmployeeId(employeeId, conn);

        if (countWorkingDays(employeeId, startDate, endDate, schedules) == 0) {
            throw new BusinessException(
                    "El periodo no contiene días de trabajo del empleado"
            );
        }

        for (var ref = new Object() {
            int year = startDate.getYear();
        };
             ref.year <= endDate.getYear();
             ref.year++) {

            LocalDate from = later(
                    startDate,
                    LocalDate.of(ref.year, 1, 1)
            );

            LocalDate to = earlier(
                    endDate,
                    LocalDate.of(ref.year, 12, 31)
            );

            int requestedDays =
                    countWorkingDays(employeeId, from, to, schedules);

            int committedDays = requests.stream()
                    .filter(r -> type.name().equals(r.type()))
                    .filter(r -> isCommitted(r.status()))
                    .mapToInt(r -> countWorkingDays(
                            employeeId,
                            later(r.startDate(), LocalDate.of(ref.year, 1, 1)),
                            earlier(r.endDate(), LocalDate.of(ref.year, 12, 31)),
                            schedules
                    ))
                    .sum();

            if (committedDays + requestedDays > annualLimit) {
                throw new BusinessException(
                        "Se supera el límite anual de "
                                + (type == LeaveType.VACATION
                                ? "vacaciones"
                                : "permisos personales")
                                + " para el año " + ref.year
                );
            }
        }
    }

    static void validateTeamCoverage(
            int employeeId,
            int teamId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn
    ) throws PersistenceException {
        List<EmployeeGateway.EmployeeDto> employees =
                EMPLOYEES.findByTeamId(teamId, conn);

        List<LeaveRequestDto> requests =
                REQUESTS.findByTeamIdAndDateRange(
                        teamId, startDate, endDate, conn
                );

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
                if (employee.id() == employeeId
                        || !Boolean.TRUE.equals(employee.isActive())
                        || isOnLeave(employee.id(), date, requests)) {
                    continue;
                }

                ScheduleGateway.ScheduleDto schedule =
                        findSchedule(employee.id(), date, schedules);

                if (schedule == null) {
                    continue;
                }

                LocalTime start = startTime(schedule, date.getDayOfWeek());

                if (start == null) {
                    continue;
                }

                LocalTime end = start.plusHours(
                        shiftDuration(getShiftType(schedule.shiftType()))
                );

                start = later(start, ClubOpeningHours.OPENING_TIME);
                end = earlier(end, ClubOpeningHours.CLOSING_TIME);

                if (start.isBefore(end)) {
                    intervals.add(new Interval(start, end));
                }
            }

            if (!coversOpeningHours(intervals)) {
                throw new BusinessException(
                        "No se puede garantizar la cobertura del equipo el "
                                + date
                );
            }
        }
    }

    private static ShiftType getShiftType(String s) {
        if (s == null) {
            return null;
        }

        try {
            return ShiftType.valueOf(s.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(
                    "El tipo de turno no es válido: " + s
            );
        }
    }

    private static int countWorkingDays(
            int employeeId,
            LocalDate from,
            LocalDate to,
            List<ScheduleGateway.ScheduleDto> schedules
    ) {
        if (to.isBefore(from)) {
            return 0;
        }

        int count = 0;

        for (LocalDate date = from;
             !date.isAfter(to);
             date = date.plusDays(1)) {

            if (!ClubOpeningHours.isOpenDay(date.getDayOfWeek())) {
                continue;
            }

            ScheduleGateway.ScheduleDto schedule =
                    findSchedule(employeeId, date, schedules);

            if (schedule != null
                    && startTime(schedule, date.getDayOfWeek()) != null) {
                count++;
            }
        }

        return count;
    }

    private static ScheduleGateway.ScheduleDto findSchedule(
            int employeeId,
            LocalDate date,
            List<ScheduleGateway.ScheduleDto> schedules
    ) {
        return schedules.stream()
                .filter(s -> s.employeeId() == employeeId
                        && !date.isBefore(s.startDate())
                        && !date.isAfter(s.endDate()))
                .max(Comparator.comparing(
                        ScheduleGateway.ScheduleDto::startDate
                ))
                .orElse(null);
    }

    private static LocalTime startTime(
            ScheduleGateway.ScheduleDto schedule,
            DayOfWeek day
    ) {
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

    private static int shiftDuration(ShiftType shiftType) {
        if (shiftType == null) {
            throw new BusinessException("El tipo de turno no está definido");
        }
        return shiftType.durationHours;
    }

    private static boolean isOnLeave(
            int employeeId,
            LocalDate date,
            List<LeaveRequestDto> requests
    ) {
        return requests.stream().anyMatch(r ->
                r.employeeId() == employeeId
                        && !date.isBefore(r.startDate())
                        && !date.isAfter(r.endDate())
                        && isCommitted(r.status())
        );
    }

    private static boolean isCommitted(String status) {
        return LeaveStatus.PENDING.name().equalsIgnoreCase(status)
                || LeaveStatus.APPROVED.name().equalsIgnoreCase(status);
    }

    private static boolean coversOpeningHours(List<Interval> intervals) {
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

    private static LocalDate later(LocalDate a, LocalDate b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalDate earlier(LocalDate a, LocalDate b) {
        return a.isBefore(b) ? a : b;
    }

    private static LocalTime later(LocalTime a, LocalTime b) {
        return a.isAfter(b) ? a : b;
    }

    private static LocalTime earlier(LocalTime a, LocalTime b) {
        return a.isBefore(b) ? a : b;
    }

    private record Interval(LocalTime start, LocalTime end) {
    }
}