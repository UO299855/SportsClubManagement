package clubmanagement.model.service.team;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.Team;

import java.util.List;

public interface TeamService {
    List<Employee> getAllEmployeesForThisTeam(Team team);
    List<Team> getAllTeams();
    Team createTeam(String teamName, List<Integer> employeeIds, List<Facility> facilities);

    boolean leaveTeamless(List<Employee> employees);
}