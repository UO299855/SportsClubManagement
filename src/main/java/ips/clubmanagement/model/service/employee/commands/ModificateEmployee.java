package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.builder.EmployeeDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.employee.validators.EmployeeValidator;

import java.sql.Connection;
import java.sql.SQLException;

public class ModificateEmployee {
    private final Employee employee;

    public ModificateEmployee(Employee employee) {
        this.employee = employee;
    }

    public void execute() {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        EmployeeValidator.validatePersonalData(employee);
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        try (Connection conn = new AppDatabase().getConnection()) {
            EmployeeDto storedEmployee = employees.findById(employee.getId(), conn)
                    .orElseThrow(() -> new BusinessException("El empleado no existe."));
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
        } catch (PersistenceException exception) {
            throw new BusinessException(exception);
        } catch (SQLException exception) {
            throw new AppDbSetupException(exception);
        }
    }
}
