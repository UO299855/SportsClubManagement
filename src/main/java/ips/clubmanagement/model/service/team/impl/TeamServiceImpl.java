package ips.clubmanagement.model.service.team.impl;

import ips.clubmanagement.db.tdg.FacilityGateway;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.TeamGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.service.ScheduleService;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.team.impl.command.CreateTeam;
import ips.clubmanagement.model.service.team.impl.command.LeaveEmployeesTeamless;

import java.util.List;

public class TeamServiceImpl implements TeamService {

    private final ScheduleGateway schGtw = Factories.persistence.createScheduleGateway();
    private final TeamGateway teamGtw = Factories.persistence.createTeamGateway();
    private final FacilityGateway facilityGateway = Factories.persistence.createFacilityGateway();

    private ScheduleService schSrv;


    @Override
    public List<Employee> getAllEmployeesForThisTeam(Team team) {
        return List.of();
    }

    @Override
    public List<Team> getAllTeams() {
        return List.of();
    }

    @Override
    public Team createTeam(String teamName, List<Integer> employeeIds, List<Integer> facilityIds) {
        return CommandExecutor.execute(new CreateTeam(teamName, employeeIds, facilityIds));
    }

    @Override
    public boolean leaveTeamless(List<Employee> employees) {
        return CommandExecutor.execute(new LeaveEmployeesTeamless(employees));
    }
    
}
