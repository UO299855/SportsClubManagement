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

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;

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
            int employeeId;
            int scheduleId;
            try {
                EmployeeDto dto = new EmployeeDtoBuilder()
                        .withName(employee.getName().trim())
                        .withRole(employee.getRole().name())
                        .withIsActive(employee.isActive())
                        .withVacationDays(employee.getVacationDays())
                        .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                        .build();
                employeeId = employeeGateway.insert(dto, conn);

                ScheduleDto scheduleDto = new ScheduleDto(null, employeeId,
                        schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                        schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                        schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                        schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                        schedule.getStartTime(DayOfWeek.SUNDAY));
                scheduleId = scheduleGateway.insert(scheduleDto, conn);

                conn.commit();

            } catch (PersistenceException | SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
            employee.setId(employeeId);
            employee.setName(employee.getName().trim());
            employee.setTeam(null);
            schedule.setId(scheduleId);
            schedule.setEmployee(employee);
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }

    private void validateEmployee(Employee employee, Schedule schedule) {
        if (employee == null || employee.getName() == null || employee.getName().isBlank()) {
            throw new BusinessException("Debes introducir el nombre del empleado.");
        }
        if (employee.getId() != null) {
            throw new BusinessException("El empleado ya tiene un identificador; no se puede dar de alta de nuevo.");
        }
        if (employee.getRole() == null) {
            throw new BusinessException("Debes seleccionar el rol del empleado.");
        }
        if (employee.getVacationDays() < 0 || employee.getPersonalLeaveDays() < 0) {
            throw new BusinessException("Los días de vacaciones y asuntos propios no pueden ser negativos.");
        }
        if (schedule == null || schedule.getShiftType() == null) {
            throw new BusinessException("Debes proporcionar una jornada y su tipo.");
        }
        if (schedule.getId() != null) {
            throw new BusinessException("La jornada debe ser nueva.");
        }
        if (schedule.getStartDate() == null || schedule.getEndDate() == null) {
            throw new BusinessException("Debes proporcionar las fechas de vigencia de la jornada.");
        }
        if (schedule.getEndDate().isBefore(schedule.getStartDate())) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        // Las fechas de inicio y fin están incluidas en la vigencia.
        if (schedule.getEndDate().isBefore(schedule.getStartDate().plusDays(Schedule.MIN_DURATION_DAYS - 1))) {
            throw new BusinessException("La jornada debe tener una vigencia mínima de una semana (7 días).");
        }
        int hours = schedule.getShiftType().durationHours;
        if (schedule.getStartTimes() == null || schedule.getStartTimes().size() != 5) {
            throw new BusinessException("Debes seleccionar exactamente 5 días de trabajo para cumplir "
                    + (hours * 5) + " horas semanales.");
        }
        for (Map.Entry<DayOfWeek, LocalTime> entry : schedule.getStartTimes().entrySet()) {
            LocalTime start = entry.getValue();
            if (entry.getKey() == null || entry.getKey() == DayOfWeek.SUNDAY) {
                throw new BusinessException("El club abre de lunes a sábado.");
            }
            if (start == null || start.isBefore(Schedule.OPENING_TIME)
                    || start.isAfter(Schedule.CLOSING_TIME.minusHours(hours))) {
                throw new BusinessException("El horario del " + entry.getKey()
                        + " debe estar entre las " + Schedule.OPENING_TIME + " y las " + Schedule.CLOSING_TIME
                        + " y durar exactamente " + hours + " horas seguidas.");
            }
            if (start.getMinute() != 0 || start.getSecond() != 0 || start.getNano() != 0) {
                throw new BusinessException("El horario del " + entry.getKey()
                        + " debe empezar a una hora en punto.");
            }
        }
    }

}

