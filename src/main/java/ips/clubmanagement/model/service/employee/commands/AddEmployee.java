package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.db.tdg.builder.EmployeeDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;

public class AddEmployee {

    private final Employee employee;
    private final Schedule schedule;

    public AddEmployee(Employee employee, Schedule schedule) {
        this.employee = employee;
        this.schedule = schedule;
    }

    public void execute() {
        validateEmployee(employee, schedule);

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        try (Connection conn = new AppDatabase().getConnection()) {
            conn.setAutoCommit(false);
            try {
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

                conn.commit();

            } catch (PersistenceException | SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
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
