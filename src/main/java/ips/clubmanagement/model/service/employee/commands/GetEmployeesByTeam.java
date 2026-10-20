package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class GetEmployeesByTeam implements Command<Map<Team, List<Employee>>> {

    private final boolean keepAdmins;
    private final boolean keepNulls;

    public GetEmployeesByTeam(boolean keepAdmins, boolean keepNulls) {
        this.keepAdmins = keepAdmins;
        this.keepNulls = keepNulls;
    }

    @Override
    public Map<Team, List<Employee>> execute(Connection conn) throws PersistenceException {
        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        List<EmployeeDto> employeeDtos = employeeGateway.findAll(conn);
        if(!keepAdmins) {
            employeeDtos = employeeDtos.stream().filter(
                dto -> !Role.ADMIN.toString().equals(dto.role())
            ).toList();
        }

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
        Map<Team, List<Employee>> map = employeeDtos.stream()
                .filter(dto -> dto.teamId() != null) // Exclude employees that are not on any teams
                .map(dto -> EmployeeCreator.createEmployee(dto, teamInstances.get(dto.teamId())))
                .collect(Collectors.groupingBy(Employee::getTeam));

        if(!keepNulls) return map;
        List<Employee> noTeamEmployees = employeeDtos.stream()
                .filter(dto -> dto.teamId() == null)
                .map(EmployeeCreator::createWitoutTeam)
                .toList();
        if(!noTeamEmployees.isEmpty())
            map.put(null, noTeamEmployees);
        return map;


    }
}

