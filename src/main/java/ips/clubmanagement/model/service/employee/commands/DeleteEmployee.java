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

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public class DeleteEmployee {

    private final Employee employee;

    public DeleteEmployee(Employee employee) {
        this.employee = employee;
    }

    public void execute() {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();

        try (Connection conn = new AppDatabase().getConnection()) {
            Optional<EmployeeDto> result = employeeGateway.findById(employee.getId(), conn);

            if (result.isEmpty()) {
                throw new BusinessException("El empleado no existe.");
            }
            EmployeeDto employeeDto = result.get();
            if (!employeeDto.isActive()) {
                throw new BusinessException("El empleado ya está desactivado.");
            }

            // Se desactiva el empleado, en lugar de eliminarlo de la base de datos
            EmployeeDto inactiveEmployee = new EmployeeDtoBuilder(employeeDto)
                    .withIsActive(false)
                    .build();
            boolean updated = employeeGateway.update(inactiveEmployee, conn);
            if (!updated) {
                throw new BusinessException("No se ha podido desactivar el empleado.");
            }
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}
