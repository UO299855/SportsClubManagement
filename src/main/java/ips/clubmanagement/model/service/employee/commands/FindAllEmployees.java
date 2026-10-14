package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class FindAllEmployees {

    public List<Employee> execute() {
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        try(Connection conn = new AppDatabase().getConnection()) {
            List<EmployeeDto> employeeDtos = employeeGateway.findAll(conn);
            return employeeDtos.stream().map(EmployeeCreator::createEmployee).toList();
        } catch(PersistenceException e) {
            throw new BusinessException(e);
        } catch(SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}

