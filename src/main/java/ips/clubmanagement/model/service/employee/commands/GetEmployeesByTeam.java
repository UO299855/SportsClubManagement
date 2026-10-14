package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class GetEmployeesByTeam {

    public Map<Team, List<Employee>> execute() {
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        try (Connection conn = new AppDatabase().getConnection()) {
            List<EmployeeDto> employeeDtos = employeeGateway.findAll(conn);

            // Create a single Team per id
            Map<Integer, Team> teamInstances = employeeDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .collect(Collectors.toMap(
                            EmployeeDto::teamId,
                            dto -> new TeamBuilder()
                                    .withId(dto.teamId())
                                    .withName(dto.teamName())
                                    .build(),
                            (existing, replacement) -> existing // Avoids key duplicates
                    ));

            // Map all dtos to the same team
            return employeeDtos.stream()
                    .filter(dto -> dto.teamId() != null) // Exclude employees that are not on any teams
                    .map(dto -> EmployeeCreator.createEmployee(dto, teamInstances.get(dto.teamId())))
                    .collect(Collectors.groupingBy(Employee::getTeam));

        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}

