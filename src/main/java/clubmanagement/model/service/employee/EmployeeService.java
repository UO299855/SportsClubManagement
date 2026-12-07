package clubmanagement.model.service.employee;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.Team;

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
    void addEmployee(Employee employee, Schedule schedule, String username, String password);
    void deleteEmployee(Employee employee);
    void modificateEmployeeAndSchedule(Employee employee, Schedule schedule);
    void modificateEmployeeAndSchedule(Employee employee, Schedule schedule, int employeeId,
                                      String username, String newPassword);
    List<Employee> employeesWithoutTeam();
    List<Employee> employeesWithoutTeam(boolean leaveAdminsOut);
    Optional<Employee> findById(int employeeId);
}
