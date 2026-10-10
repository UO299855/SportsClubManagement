package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;

import java.util.List;

public interface EmployeeService {

    public List<Employee> findAllEmployees();
    void addEmployee(Employee employee, Schedule schedule);
    Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork);
    Map<Team, List<Employee>> getEmployeesByTeam();
}
