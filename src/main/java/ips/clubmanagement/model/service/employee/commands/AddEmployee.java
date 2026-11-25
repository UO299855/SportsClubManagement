package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;

import java.sql.Connection;
import java.time.DayOfWeek;

public class AddEmployee implements Command<Void> {

    private final Employee employee;
    private final Schedule schedule;

    public AddEmployee(Employee employee, Schedule schedule) {
        this.employee = employee;
        this.schedule = schedule;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        validateEmployee(employee, schedule);

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        EmployeeValidator.validateUniqueDataManager(employee, employeeGateway, conn);
        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        EmployeeDto dto = new EmployeeDtoBuilder()
                .withName(employee.getName().trim())
                .withRole(employee.getRole().name())
                .withIsActive(employee.isActive())
                .withVacationDays(employee.getVacationDays())
                .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                .build();
        int employeeId = employeeGateway.insert(dto, conn);

        ScheduleDto scheduleDto = new ScheduleDto(null, employeeId,
                schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                schedule.getStartTime(DayOfWeek.SUNDAY));
        scheduleGateway.insert(scheduleDto, conn);
        return null;
    }

    private void validateEmployee(Employee employee, Schedule schedule) {
        EmployeeValidator.validatePersonalData(employee);
        if (employee.getId() != null) {
            throw new BusinessException("El empleado ya tiene un identificador; no se puede dar de alta de nuevo.");
        }

        EmployeeValidator.validateSchedule(schedule);
        if (schedule.getId() != null) {
            throw new BusinessException("La jornada debe ser nueva.");
        }
    }
}
