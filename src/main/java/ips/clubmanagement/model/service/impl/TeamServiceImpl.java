package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.TeamService;

import java.util.List;

public class TeamServiceImpl implements TeamService {
    @Override
    public List<Employee> getAllEmployeesForThisTeam(Team team) {
        return List.of();
    }

    @Override
    public List<Team> getAllTeams() {
        return List.of();
    }

    @Override
    public Team createTeam(String teamName, List<String> employeeIds, List<String> facilityIds) {
        return null;
    }
    
}
