package ips.clubmanagement.model.service.employee.impl;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.employee.commands.*;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class EmployeeServiceImpl implements EmployeeService {

    @Override
    public List<Employee> findAllEmployees() {
        return new FindAllEmployees().execute();
    }

    @Override
    public void addEmployee(Employee employee, Schedule schedule) {
        new AddEmployee(employee, schedule).execute();
    }

    @Override
    public List<Employee> employeesWithoutTeam() {
        return employeesWithoutTeam(true);
    }

    @Override
    public List<Employee> employeesWithoutTeam(boolean leaveAdminsOut) {
        return new FindWithoutTeam(leaveAdminsOut).findWithoutTeam();
    }

    @Override
    public Optional<Employee> findById(int employeeId) {
        return new FindEmployeeById(employeeId).execute();
    }

    @Override
    public Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork) {
        return new ScheduleForEmployee(employee, dateOfWork).execute();
    }

    @Override
    public Map<Team, List<Employee>> getEmployeesByTeam() {
        return new GetEmployeesByTeam(true,false).execute();
    }

    @Override
    public Map<Team, List<Employee>> getEmployeesByTeam(boolean keepAdmins, boolean keepNulls) {
        return new GetEmployeesByTeam(keepAdmins,keepNulls).execute();
    }


}
