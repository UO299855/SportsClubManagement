package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindAllEmployees implements Command<List<Employee>> {

    @Override
    public List<Employee> execute(Connection conn) throws PersistenceException {
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        List<EmployeeDto> employeeDtos = employeeGateway.findAll(conn);
        return employeeDtos.stream().map(EmployeeCreator::createEmployee).toList();
    }
}

