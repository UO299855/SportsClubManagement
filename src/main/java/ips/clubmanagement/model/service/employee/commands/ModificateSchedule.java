package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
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
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;
import ips.clubmanagement.model.service.employee.validators.TeamCoverageValidator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ModificateSchedule {
    private final Schedule schedule;

    public ModificateSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    public void execute() {
        try (Connection conn = new AppDatabase().getConnection()) {
            conn.setAutoCommit(false);
            try {
                updateSchedule(conn);
                conn.commit();
            } catch (PersistenceException | SQLException | RuntimeException exception) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    exception.addSuppressed(rollbackError);
                }
                throw exception;
            }
        } catch (PersistenceException exception) {
            throw new BusinessException(exception);
        } catch (SQLException exception) {
            throw new AppDbSetupException(exception);
        }
    }

    private void updateSchedule(Connection conn) throws PersistenceException {
        EmployeeValidator.validateSchedule(schedule);
        Employee employee = schedule.getEmployee();
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        if (schedule.getId() == null || schedule.getId() <= 0) {
            throw new BusinessException("Debes seleccionar una jornada existente.");
        }
        int employeeId = employee.getId();
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        ScheduleGateway schedules = Factories.persistence.createScheduleGateway();
        EmployeeDto storedEmployee = employees.findById(employeeId, conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        ScheduleDto previous = validateStoredSchedule(employeeId, schedules, conn);
        if (!schedules.update(createScheduleDto(employeeId), conn)) {
            throw new BusinessException("No se ha podido actualizar la jornada.");
        }
        if (storedEmployee.teamId() != null) {
            validateTeamCoverage(storedEmployee.teamId(), previous, employees, schedules, conn);
        }
    }

    private ScheduleDto validateStoredSchedule(int employeeId, ScheduleGateway gateway, Connection conn) throws PersistenceException {
        Optional<ScheduleDto> result = gateway.findById(schedule.getId(), conn);
        if (result.isEmpty()) {
            throw new BusinessException("La jornada no existe.");
        }
        if (!Integer.valueOf(employeeId).equals(result.get().employeeId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }
        for (ScheduleDto other : gateway.findByEmployeeId(employeeId, conn)) {
            if (!other.id().equals(schedule.getId())
                    && !schedule.getStartDate().isAfter(other.endDate())
                    && !schedule.getEndDate().isBefore(other.startDate())) {
                throw new BusinessException("La vigencia coincide con otra jornada del empleado.");
            }
        }
        return result.get();
    }

    private void validateTeamCoverage(int teamId, ScheduleDto previous,
                                      EmployeeGateway employees, ScheduleGateway schedules,
                                      Connection conn) throws PersistenceException {
        //todos los schedules a validar los guardamos en teamSchedules, para luego pasarlos a TeamCoverageValidator
        List<Schedule> teamSchedules = new ArrayList<>();
        for (EmployeeDto member : employees.findByTeamId(teamId, conn)) {
            if (!member.isActive()) continue;
            Employee teamEmployee = EmployeeCreator.createEmployee(member);
            for (ScheduleDto dto : schedules.findByEmployeeId(member.id(), conn)) {
                teamSchedules.add(ScheduleCreator.createSchedule(dto, teamEmployee));
            }
        }
        // También se revisan las fechas que dejaban de cubrirse al acortar o mover la jornada.
        LocalDate start = previous.startDate();
        if (schedule.getStartDate().isBefore(start)) start = schedule.getStartDate();
        LocalDate end = previous.endDate();
        if (schedule.getEndDate().isAfter(end)) end = schedule.getEndDate();
        //Los pasamos al validador:
        TeamCoverageValidator.validate(start, end, teamSchedules);
    }

    private ScheduleDto createScheduleDto(int employeeId) {
        return new ScheduleDto(schedule.getId(), employeeId,
                schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                schedule.getStartTime(DayOfWeek.SUNDAY));
    }
}
