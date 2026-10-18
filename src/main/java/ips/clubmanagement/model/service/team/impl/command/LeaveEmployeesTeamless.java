package ips.clubmanagement.model.service.team.impl.command;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.TeamGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.ScheduleService;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class LeaveEmployeesTeamless implements Command<Boolean> {

    private final EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
    private final TeamGateway teamGateway = Factories.persistence.createTeamGateway();
    private final ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
    private final ScheduleService scheduleService = Factories.service.createScheduleService();

    private final List<Employee> employees;

    public LeaveEmployeesTeamless(List<Employee> employees) {
        if(employees == null) throw new IllegalArgumentException("Null employee list");
        this.employees = employees;
    }

    private <T> Map<Integer, Integer> findIdOccurrenceN(List<T> instances, Function<T, Integer> getTeamId) {
        Map<Integer, Integer> occurrences = new HashMap<>();
        for(T x : instances) {
            Integer teamId = getTeamId.apply(x);
            int count = occurrences.getOrDefault(teamId, 0);
            occurrences.put(teamId, ++count);
        }
        return occurrences;
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {
        if(this.employees.isEmpty()) return true;
        var selectedTeamOccurrences = findIdOccurrenceN(
                this.employees,
                f -> f.getTeam().getId()
        );
        var employeeDtos = employeeGateway.findAll(conn);
        var totalTeamOcurrences = findIdOccurrenceN(
                employeeDtos, EmployeeGateway.EmployeeDto::teamId
        );
        checkEnoughEmployees(selectedTeamOccurrences, totalTeamOcurrences);
        checkTeamsCoverage(conn);
        return teamGateway.leaveEmployeesTeamless(
                this.employees.stream().map(Employee::getId).toList(),
                conn
        );
    }

    private void checkTeamsCoverage(Connection conn) throws PersistenceException {
        var employeesByTeam =
                this.employees.stream()
                .collect(Collectors.groupingBy(Employee::getTeam));
        var allScheduleDtos = scheduleGateway.findByTeamIds(
                employeesByTeam.keySet().stream().map(Team::getId).toList(),
                conn);
        for (Entry<Team, List<Employee>> entry : employeesByTeam.entrySet()) {
            var team = entry.getKey();
            var employees = entry.getValue();

            var restOfSchedules = allScheduleDtos.stream()
                .filter(schDto -> schDto.teamId().equals(team.getId()))
                .filter(schDto -> employees.stream()
                    .noneMatch(employee -> employee.getId().equals(schDto.employeeId())))
                .map(dto -> ScheduleCreator.createSchedule(dto,null))
                .toList();

            this.scheduleService.checkWorkCoverage(restOfSchedules);
        }
    }

    private void checkEnoughEmployees(Map<Integer,Integer> selectedTeamOccurrences,
        Map<Integer,Integer> totalTeamOcurrences) {

        for(Map.Entry<Integer, Integer> selectedEntry : selectedTeamOccurrences.entrySet()) {
            int total = totalTeamOcurrences.getOrDefault(selectedEntry.getKey(),0);
            if(total - selectedEntry.getValue() < Team.MIN_EMPLOYEES) {
                throw new BusinessException(String.format(
                        "No se pueden desvincular: El equipo de id" +
                                "%d se quedaría sin suficientes empleados",
                        selectedEntry.getKey()
                ));
            }
        }
    }
}
