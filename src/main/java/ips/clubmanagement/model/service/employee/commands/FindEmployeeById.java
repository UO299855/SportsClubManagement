package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.AppDbSetupException;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

public class FindEmployeeById {

    private final int employeeId;

    public FindEmployeeById(int employeeId) {
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Employee ID must be positive.");
        }
        this.employeeId = employeeId;
    }

    public Optional<Employee> execute() {
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        try(Connection conn = new AppDatabase().getConnection()) {
            Optional<EmployeeGateway.EmployeeDto> employeeDto = employeeGateway.findById(employeeId, conn);
            return employeeDto.map(EmployeeCreator::createEmployee);
        } catch(PersistenceException e) {
            throw new BusinessException(e);
        } catch(SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}