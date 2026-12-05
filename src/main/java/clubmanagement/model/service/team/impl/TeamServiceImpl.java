package clubmanagement.model.service.team.impl;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.Team;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.team.TeamService;
import clubmanagement.model.service.team.impl.command.CreateTeam;
import clubmanagement.model.service.team.impl.command.LeaveEmployeesTeamless;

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
