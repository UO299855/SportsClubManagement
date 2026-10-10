package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface EmployeeService {

    public List<Employee> findAllEmployees();
    void addEmployee(Employee employee, Schedule schedule);
    Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork);
    Map<Team, List<Employee>> getEmployeesByTeam();
}
