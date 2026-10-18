package ips.clubmanagement.model.service.team.impl;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.team.impl.command.CreateTeam;
import ips.clubmanagement.model.service.team.impl.command.LeaveEmployeesTeamless;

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
    public Team createTeam(String teamName, List<Integer> employeeIds, List<Facility> facilities) {
        return CommandExecutor.execute(new CreateTeam(teamName, employeeIds, facilities));
    }

    @Override
    public boolean leaveTeamless(List<Employee> employees) {
        return CommandExecutor.execute(new LeaveEmployeesTeamless(employees));
    }
    
}
