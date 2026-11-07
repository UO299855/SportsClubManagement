package ips.clubmanagement.model.service.schedule.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.type.TimeInterval;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class ScheduleServiceImpl implements ScheduleService {
    @Override
    public Map<Employee, List<Schedule>> schedulesByEmployee() {
        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        try(Connection conn = new AppDatabase().getConnection()) {
            List<ScheduleGateway.ScheduleDto> scheduleDtos = scheduleGateway.findAll(conn);
            List<EmployeeGateway.EmployeeDto> employeeDtos = employeeGateway.findAll(conn);

            Map<Integer, Employee> employeesById = new HashMap<>();
            Map<Employee, List<Schedule>> schedulesMap = new HashMap<>();
            fillEmployeesById(employeeDtos, employeesById, schedulesMap);
            fillSchedulesMap(scheduleDtos, employeesById, schedulesMap);

            return schedulesMap;
        } catch (PersistenceException | SQLException e) {
            throw new BusinessException(e);
        }
    }

    @Override
    public Optional<TimeInterval> shiftForDate(List<Schedule> schedules, LocalDate date) {
        if(date == null) return Optional.empty();
        DayOfWeek dateDayOfWeek = date.getDayOfWeek();
        for(Schedule schedule : schedules) {
            if(scheduleContainsDate(schedule, date)) {
                LocalTime startTime = schedule.getStartTime(dateDayOfWeek);
                if(startTime == null) return Optional.empty();
                return Optional.of(new TimeInterval(startTime,
                        startTime.plusHours(schedule.getShiftType().durationHours)));
            }
        }
        return Optional.empty();
    }

    @Override
    public Optional<TimeInterval> shiftForDate(Schedule schedule, LocalDate date) {
        DayOfWeek dateDayOfWeek = date.getDayOfWeek();
        if(scheduleContainsDate(schedule, date)) {
            LocalTime startTime = schedule.getStartTime(dateDayOfWeek);
            if(startTime == null) return Optional.empty();
            return Optional.of(new TimeInterval(startTime,
                    startTime.plusHours(schedule.getShiftType().durationHours)));
        }
        return Optional.empty();
    }

    @Override
    public List<TimeInterval> allShiftsForDate(List<Schedule> teamSchedules, LocalDate date) {
        List<TimeInterval> intervals = new ArrayList<>();
        for(Schedule schedule : teamSchedules) {
            Optional<TimeInterval> optInterval = shiftForDate(schedule, date);
            if(optInterval.isPresent()) intervals.add(optInterval.get());
        }
        return intervals;
    }

    @Override
    public boolean scheduleContainsDate(Schedule schedule, LocalDate date) {
        if (date == null || schedule.getStartDate() == null || schedule.getEndDate() == null) {
            return false;
        }
        return !date.isBefore(schedule.getStartDate()) && !date.isAfter(schedule.getEndDate());
    }

    @Override
    public void checkWorkCoverage(List<Schedule> teamMemberSchedules) {
        LocalDate today = LocalDate.now();
        LocalDate endDateLimit = today.plusDays(Schedule.CHECK_TIME_HORIZON);
        List<Schedule> relevantSchedules = teamMemberSchedules.stream().filter(
                schedule -> !schedule.getEndDate().isBefore(today)
                                        && !schedule.getStartDate().isAfter(endDateLimit)
        ).toList();

        for(LocalDate date = today; date.isBefore(endDateLimit); date = date.plusDays(1)) {
            if(date.getDayOfWeek() == DayOfWeek.SUNDAY) continue;
            if (!isDayCovered(date, relevantSchedules)) {
                throw new BusinessException("El día "
                        + date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                        + " no queda cubierto por la configuración de horarios");
            }
        }
    }

    private boolean isDayCovered(LocalDate date, List<Schedule> schedules) {
        List<TimeInterval> intervals = allShiftsForDate(schedules, date);
        if (intervals.isEmpty()) return false;

        // Sort by start time
        Collections.sort(intervals);

        // Merge intervals and check coverage
        LocalTime currentCoverageEnd = Schedule.OPENING_TIME;
        for (TimeInterval interval : intervals) {
            // If the interval starts after our current limit, there is a gap that we cannot cover
            // (as intervals are sorted through start time)
            if (interval.startTime().isAfter(currentCoverageEnd)) return false;

            // Extend coverage if our interval ends after our limit
            if (interval.endTime().isAfter(currentCoverageEnd)) currentCoverageEnd = interval.endTime();

            // If we have already checked all the way to closing time, the day is covered
            if (!currentCoverageEnd.isBefore(Schedule.CLOSING_TIME)) return true;
        }

        return !currentCoverageEnd.isBefore(Schedule.CLOSING_TIME);
    }

    private void fillEmployeesById(List<EmployeeDto> employeeDtos, Map<Integer, Employee> employeesById,
        Map<Employee, List<Schedule>> schedulesMap) {
        for (EmployeeDto empDto : employeeDtos) {
            Employee employee = EmployeeCreator.createEmployee(empDto);
            schedulesMap.put(employee, new ArrayList<>());
            employeesById.put(employee.getId(), employee);
        }
    }

    private void fillSchedulesMap(List<ScheduleDto> scheduleDtos, Map<Integer, Employee> employeesById,
        Map<Employee, List<Schedule>> schedulesMap) {

        for(ScheduleDto scheduleDto : scheduleDtos) {
            Employee employee = employeesById.get(scheduleDto.employeeId());
            schedulesMap.get(employee).add(
                    ScheduleCreator.createSchedule(scheduleDto, employee)
            );
        }
    }
}
