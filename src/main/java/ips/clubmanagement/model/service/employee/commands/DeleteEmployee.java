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
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.employee.validators.TeamCoverageValidator;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;
import ips.clubmanagement.model.service.employee.validators.TrainerCoursesValidator;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class DeleteEmployee implements Command<Void> {

    private final Employee employee;

    public DeleteEmployee(Employee employee) {
        this.employee = employee;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        TrainerCoursesValidator.lockEmployee(employee.getId(), conn);

        Optional<EmployeeDto> result = employeeGateway.findById(employee.getId(), conn);
        if (result.isEmpty()) {
            throw new BusinessException("El empleado no existe.");
        }
        EmployeeDto employeeDto = result.get();
        EmployeeValidator.validateNonAdminRole(employeeDto.role());
        if (!employeeDto.isActive()) {
            throw new BusinessException("El empleado ya está desactivado.");
        }
        if (employeeDto.teamId() != null) {
            validateTeamCoverage(employeeDto, employeeGateway,
                    Factories.persistence.createScheduleGateway(), conn);
        }

        TrainerCoursesValidator.validateNoCourses(employee.getId(), "desactivar al empleado", conn);

        // Se desactiva el empleado, en lugar de eliminarlo de la base de datos
        EmployeeDto inactiveEmployee = new EmployeeDtoBuilder(employeeDto)
                .withIsActive(false)
                .build();
        boolean updated = employeeGateway.update(inactiveEmployee, conn);
        if (!updated) {
            throw new BusinessException("No se ha podido desactivar el empleado.");
        }
        return null;
    }

    private void validateTeamCoverage(EmployeeDto storedEmployee, EmployeeGateway employees,
                                      ScheduleGateway schedules, Connection conn) throws PersistenceException {
        List<Schedule> teamSchedules = new ArrayList<>();
        for (EmployeeDto member : employees.findByTeamId(storedEmployee.teamId(), conn)) {
            if (member.id().equals(storedEmployee.id())) continue;
            Employee teamEmployee = EmployeeCreator.createEmployee(member);
            for (ScheduleDto dto : schedules.findByEmployeeId(member.id(), conn)) {
                teamSchedules.add(ScheduleCreator.createSchedule(dto, teamEmployee));
            }
        }
        // Solo se revisa la cobertura que se pierde desde la desactivación, no las jornadas pasadas.
        LocalDate today = LocalDate.now();
        for (ScheduleDto previous : schedules.findByEmployeeId(storedEmployee.id(), conn)) {
            if (previous.endDate().isBefore(today)) continue;
            LocalDate start = previous.startDate().isBefore(today) ? today : previous.startDate();
            var requests = Factories.persistence.createLeaveRequestGateway() //Vacaciones o permisos de empleado
                    .findByTeamIdAndDateRange(storedEmployee.teamId(), start, previous.endDate(), conn);
            TeamCoverageValidator.validate(storedEmployee.teamName(), start, previous.endDate(), teamSchedules, requests);
        }
    }
}
