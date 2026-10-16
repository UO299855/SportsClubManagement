package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Team;

import java.util.List;

public interface TeamService {
    List<Employee> getAllEmployeesForThisTeam(Team team);
    List<Team> getAllTeams();
    Team createTeam(String teamName, List<Integer> employeeIds, List<Integer> facilityIds);
}