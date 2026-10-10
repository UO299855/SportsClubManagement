package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface EmployeeService {

    List<Employee> findAllEmployees();
    Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork);
    Map<Team, List<Employee>> getEmployeesByTeam();
}
