package ips.clubmanagement.model.service.employee;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface EmployeeService {

    public List<Employee> findAllEmployees();
    Map<Team, List<Employee>> getEmployeesByTeam();
    Map<Team, List<Employee>> getEmployeesByTeam(boolean keepAdmins, boolean keepNulls);
    Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork);
    void addEmployee(Employee employee, Schedule schedule);
    void deleteEmployee(Employee employee);
    void deleteSchedule(Schedule schedule);
    void modificateEmployeeAndSchedule(Employee employee, Schedule schedule);
    List<Employee> employeesWithoutTeam();
    List<Employee> employeesWithoutTeam(boolean leaveAdminsOut);
    Optional<Employee> findById(int employeeId);
}
