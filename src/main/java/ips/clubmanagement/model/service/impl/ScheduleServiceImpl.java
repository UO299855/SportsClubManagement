package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.ScheduleService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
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
    public boolean scheduleContainsDate(Schedule schedule, LocalDate date) {
        if (date == null || schedule.getStartDate() == null || schedule.getEndDate() == null) {
            return false;
        }
        return !date.isBefore(schedule.getStartDate()) && !date.isAfter(schedule.getEndDate());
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
