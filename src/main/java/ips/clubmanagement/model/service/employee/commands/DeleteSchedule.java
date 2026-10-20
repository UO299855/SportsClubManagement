package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.employee.validators.TeamCoverageValidator;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DeleteSchedule implements Command<Void> {

    private final Schedule schedule;

    public DeleteSchedule(Schedule schedule) {
        this.schedule = schedule;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (schedule == null || schedule.getId() == null || schedule.getId() <= 0) {
            throw new BusinessException("Debes seleccionar una jornada existente.");
        }
        if (schedule.getEmployee() == null || schedule.getEmployee().getId() == null
                || schedule.getEmployee().getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        ScheduleGateway schedules = Factories.persistence.createScheduleGateway();
        EmployeeDto employee = employees.findById(schedule.getEmployee().getId(), conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe o está desactivado."));
        ScheduleDto storedSchedule = schedules.findById(schedule.getId(), conn)
                .orElseThrow(() -> new BusinessException("La jornada no existe."));
        if (!employee.id().equals(storedSchedule.employeeId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }
        if (!storedSchedule.startDate().isAfter(LocalDate.now())) {
            throw new BusinessException("Solo se pueden eliminar jornadas que empiecen como mínimo mañana.");
        }
        if (schedules.findByEmployeeId(employee.id(), conn).size() <= 1) {
            throw new BusinessException("El empleado debe conservar al menos una jornada asignada.");
        }
        if (employee.teamId() != null) {
            validateTeamCoverage(employee, storedSchedule, employees, schedules, conn);
        }
        if (!schedules.delete(storedSchedule.id(), conn)) {
            throw new BusinessException("No se ha podido eliminar la jornada.");
        }
        return null;
    }

    private void validateTeamCoverage(EmployeeDto employee, ScheduleDto removedSchedule,
                                      EmployeeGateway employees, ScheduleGateway schedules,
                                      Connection conn) throws PersistenceException {
        List<Schedule> remainingSchedules = new ArrayList<>();
        for (EmployeeDto member : employees.findByTeamId(employee.teamId(), conn)) {
            var teamEmployee = EmployeeCreator.createEmployee(member);
            for (ScheduleDto dto : schedules.findByEmployeeId(member.id(), conn)) {
                if (!dto.id().equals(removedSchedule.id())) {
                    remainingSchedules.add(ScheduleCreator.createSchedule(dto, teamEmployee));
                }
            }
        }
        var requests = Factories.persistence.createLeaveRequestGateway()
                .findByTeamIdAndDateRange(employee.teamId(), removedSchedule.startDate(),
                        removedSchedule.endDate(), conn);
        TeamCoverageValidator.validate(employee.teamName(), removedSchedule.startDate(),
                removedSchedule.endDate(), remainingSchedules, requests);
    }
}
