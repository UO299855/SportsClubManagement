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

public class ModificateEmployee {
    private final Employee employee;
    private final Schedule schedule;

    public ModificateEmployee(Employee employee, Schedule schedule) {
        this.employee = employee;
        this.schedule = schedule;
    }

    public void execute() {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        EmployeeValidator.validatePersonalData(employee);

        // Solo se modifica la jornada si se proporciona una:
        if (schedule != null) {
            EmployeeValidator.validateSchedule(schedule);
            if (schedule.getId() == null || schedule.getId() <= 0) {
                throw new BusinessException("Debes seleccionar una jornada existente.");
            }
            if (schedule.getEmployee() != null
                    && !employee.getId().equals(schedule.getEmployee().getId())) {
                throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
            }
        }

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        try (Connection conn = new AppDatabase().getConnection()) {
            conn.setAutoCommit(false);
            try {
                Optional<EmployeeDto> result = employeeGateway.findById(employee.getId(), conn);
                if (result.isEmpty()) {
                    throw new BusinessException("El empleado no existe.");
                }
                EmployeeDto storedEmployee = result.get();
                ScheduleDto storedSchedule = null;
                if (schedule != null) {
                    storedSchedule = validateStoredSchedule(scheduleGateway, conn);
                }

                // El estado y el equipo se conservan: esta operación no los modifica.
                EmployeeDto updatedEmployee = new EmployeeDtoBuilder(storedEmployee)
                        .withName(employee.getName().trim())
                        .withRole(employee.getRole().name())
                        .withVacationDays(employee.getVacationDays())
                        .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                        .build();
                if (!employeeGateway.update(updatedEmployee, conn)) {
                    throw new BusinessException("No se ha podido actualizar el empleado.");
                }
                if (schedule != null && !scheduleGateway.update(createScheduleDto(), conn)) {
                    throw new BusinessException("No se ha podido actualizar la jornada.");
                }
                if (schedule != null && storedEmployee.teamId() != null) {
                    validateTeamCoverage(storedEmployee.teamId(), storedSchedule,
                            employeeGateway, scheduleGateway, conn);
                }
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

    private ScheduleDto validateStoredSchedule(ScheduleGateway gateway, Connection conn) throws PersistenceException {
        Optional<ScheduleDto> result = gateway.findById(schedule.getId(), conn);
        if (result.isEmpty()) {
            throw new BusinessException("La jornada no existe.");
        }
        if (!employee.getId().equals(result.get().employeeId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }
        for (ScheduleDto other : gateway.findByEmployeeId(employee.getId(), conn)) {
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

    private ScheduleDto createScheduleDto() {
        return new ScheduleDto(schedule.getId(), employee.getId(),
                schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                schedule.getStartTime(DayOfWeek.SUNDAY));
    }
}
