package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;

import java.sql.Connection;

public class ModificateEmployee implements Command<Void> {
    private final Employee employee;

    public ModificateEmployee(Employee employee) {
        this.employee = employee;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        EmployeeValidator.validatePersonalData(employee);
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        EmployeeDto storedEmployee = employees.findById(employee.getId(), conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        if (Role.ADMIN.name().equals(storedEmployee.role()) && employee.getRole() != Role.ADMIN) {
            EmployeeValidator.validateAnotherActiveAdmin(storedEmployee.id(), employees.findAll(conn));
        }
        // El estado y el equipo se conservan: esta operación no los modifica.
        EmployeeDto updatedEmployee = new EmployeeDtoBuilder(storedEmployee)
                .withName(employee.getName().trim())
                .withRole(employee.getRole().name())
                .withVacationDays(employee.getVacationDays())
                .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                .build();
        if (!employees.update(updatedEmployee, conn)) {
            throw new BusinessException("No se ha podido actualizar el empleado.");
        }
        return null;
    }
}
