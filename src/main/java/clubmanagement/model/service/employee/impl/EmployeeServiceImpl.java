package clubmanagement.model.service.employee.impl;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.Team;
import clubmanagement.model.BusinessException;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.employee.EmployeeService;
import clubmanagement.model.service.employee.commands.*;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;

public class EmployeeServiceImpl implements EmployeeService {

    @Override
    public List<Employee> findAllEmployees() {
        return CommandExecutor.execute(new FindAllEmployees());
    }

    @Override
    public void addEmployee(Employee employee, Schedule schedule) {
        addEmployee(employee, schedule, null, null);
    }

    @Override
    public void addEmployee(Employee employee, Schedule schedule,
                            String username, String password) {
        CommandExecutor.execute(new AddEmployee(employee, schedule, username, password));
    }

    @Override
    public List<Employee> employeesWithoutTeam() {
        return employeesWithoutTeam(true);
    }

    @Override
    public List<Employee> employeesWithoutTeam(boolean leaveAdminsOut) {
        return CommandExecutor.execute(new FindWithoutTeam(leaveAdminsOut));
    }

    @Override
    public void deleteEmployee(Employee employee) {
        CommandExecutor.execute(new DeleteEmployee(employee));
    }

    @Override
    public void modificateEmployeeAndSchedule(Employee employee, Schedule schedule) {
        if (employee == null && schedule == null) {
            throw new BusinessException("Debes proporcionar o datos personales o una jornada para modificar.");
        }
        int employeeId = employee != null
                ? employee.getId()
                : schedule.getEmployee().getId();
        modificateEmployeeAndSchedule(employee, schedule, employeeId, null, null);
    }

    @Override
    public void modificateEmployeeAndSchedule(Employee employee, Schedule schedule,
                                              int employeeId, String username,
                                              String newPassword) {
        boolean credentialsChanged = username != null || newPassword != null;
        if (employee == null && schedule == null && !credentialsChanged) {
            throw new BusinessException("Debes proporcionar o datos personales o una jornada para modificar.");
        }
        if (employee != null && schedule != null && schedule.getEmployee() != null
                && !Objects.equals(employee.getId(), schedule.getEmployee().getId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }

        CommandExecutor.execute(conn -> {
            if (employee != null) {
                new ModifyEmployee(employee).execute(conn);
            }
            if (schedule != null) {
                new ModificateSchedule(schedule).execute(conn);
            }
            if (credentialsChanged) {
                new UpdateEmployeeCredentials(employeeId, username, newPassword).execute(conn);
            }
            return null;
        });
    }

    @Override
    public Optional<Employee> findById(int employeeId) {
        return new FindEmployeeById(employeeId).execute();
    }

    @Override
    public Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork) {
        return CommandExecutor.execute(new ScheduleForEmployee(employee, dateOfWork));
    }

    @Override
    public Map<Team, List<Employee>> getEmployeesByTeam() {
        return CommandExecutor.execute(new GetEmployeesByTeam(true,false));
    }

    @Override
    public Map<Team, List<Employee>> getEmployeesByTeam(boolean keepAdmins, boolean keepNulls) {
        return CommandExecutor.execute(new GetEmployeesByTeam(keepAdmins,keepNulls));
    }


}
