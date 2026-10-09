package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;

import java.util.List;
import java.util.Map;

public interface TeamService {
    public List<Employee> getAllEmployeesForThisTeam(Team team);
    public List<Team> getAllTeams();
    public Map<Team, List<Employee>> getEmployeesByTeam();
    public Map<Team, List<Facility>> getFacilitiesByTeam();
}