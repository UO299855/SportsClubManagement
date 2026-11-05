package ips.clubmanagement.model.service.employee.commands;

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
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;
import ips.clubmanagement.model.service.employee.validators.TeamCoverageValidator;
import ips.clubmanagement.model.service.employee.validators.TrainerCoursesValidator;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ModificateSchedule implements Command<Void> {
    private final Schedule schedule;

    public ModificateSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        updateSchedule(conn);
        return null;
    }

    private void updateSchedule(Connection conn) throws PersistenceException {
        EmployeeValidator.validateSchedule(schedule);
        Employee employee = schedule.getEmployee();
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        if (schedule.getId() != null && schedule.getId() <= 0) {
            throw new BusinessException("Debes seleccionar una jornada existente.");
        }
        int employeeId = employee.getId();
        TrainerCoursesValidator.lockEmployee(employeeId, conn);
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        ScheduleGateway schedules = Factories.persistence.createScheduleGateway();
        EmployeeDto storedEmployee = employees.findById(employeeId, conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        EmployeeValidator.validateNonAdminRole(storedEmployee.role());
        ScheduleDto previous = validateStoredSchedule(employeeId, schedules, conn);
        if (schedule.getId() == null) {
            schedules.insert(createScheduleDto(employeeId), conn);
        } else if (!schedules.update(createScheduleDto(employeeId), conn)) {
            throw new BusinessException("No se ha podido actualizar la jornada.");
        }
        if (previous != null && storedEmployee.teamId() != null) {
            validateTeamCoverage(storedEmployee.teamId(), storedEmployee.teamName(), previous, employees, schedules, conn);
        }
        TrainerCoursesValidator.validateSchedule(employeeId, conn);
    }

    private ScheduleDto validateStoredSchedule(int employeeId, ScheduleGateway gateway, Connection conn) throws PersistenceException {
        Optional<ScheduleDto> result = schedule.getId() == null
                ? Optional.empty() : gateway.findById(schedule.getId(), conn);
        if (schedule.getId() != null && result.isEmpty()) {
            throw new BusinessException("La jornada no existe.");
        }
        if (result.isPresent() && !Integer.valueOf(employeeId).equals(result.get().employeeId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }
        for (ScheduleDto other : gateway.findByEmployeeId(employeeId, conn)) {
            if (!other.id().equals(schedule.getId())
                    && !schedule.getStartDate().isAfter(other.endDate())
                    && !schedule.getEndDate().isBefore(other.startDate())) {
                throw new BusinessException("La vigencia coincide con otra jornada del empleado.");
            }
        }
        return result.orElse(null);
    }

    private void validateTeamCoverage(int teamId, String teamName, ScheduleDto previous,
                                      EmployeeGateway employees, ScheduleGateway schedules,
                                      Connection conn) throws PersistenceException {
        // También se revisan las fechas que dejaban de cubrirse al acortar o mover la jornada.
        LocalDate start = previous.startDate();
        if (schedule.getStartDate().isBefore(start)) start = schedule.getStartDate();
        LocalDate end = previous.endDate();
        if (schedule.getEndDate().isAfter(end)) end = schedule.getEndDate();
        // Solo se valida de hoy en adelante
        LocalDate today = LocalDate.now();
        if (end.isBefore(today)) return; //Si el final ya pasó, no hay nada que validar
        if (start.isBefore(today)) start = today; //Si el inicio ya pasó, se valida desde hoy

        //todos los schedules a validar los guardamos en teamSchedules, para luego pasarlos a TeamCoverageValidator
        List<Schedule> teamSchedules = new ArrayList<>();
        for (EmployeeDto member : employees.findByTeamId(teamId, conn)) {
            Employee teamEmployee = EmployeeCreator.createEmployee(member);
            for (ScheduleDto dto : schedules.findByEmployeeId(member.id(), conn)) {
                teamSchedules.add(ScheduleCreator.createSchedule(dto, teamEmployee));
            }
        }
        var requests = Factories.persistence.createLeaveRequestGateway()
                .findByTeamIdAndDateRange(teamId, start, end, conn);
        //Los pasamos al validador:
        TeamCoverageValidator.validate(teamName, start, end, teamSchedules, requests);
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
