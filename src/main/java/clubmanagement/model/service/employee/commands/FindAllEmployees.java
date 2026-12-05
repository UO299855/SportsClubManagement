package clubmanagement.model.service.employee.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.creation.EmployeeCreator;
import clubmanagement.model.service.command.Command;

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

