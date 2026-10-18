package ips.clubmanagement.model.service.employee.impl;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.employee.commands.*;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;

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
    public void deleteEmployee(Employee employee) {
        new DeleteEmployee(employee).execute();
    }

    @Override
    public void modificateEmployeeAndSchedule(Employee employee, Schedule schedule) {
        if (employee == null && schedule == null) {
            throw new BusinessException("Debes proporcionar o datos personales o una jornada para modificar.");
        }
        if (employee != null && schedule != null && schedule.getEmployee() != null
                && !Objects.equals(employee.getId(), schedule.getEmployee().getId())) {
            throw new BusinessException("La jornada no pertenece al empleado seleccionado.");
        }

        //Esto lo cambiaré cuando tenga el CommandExecutor, para q ambas se ejecuten en la misma transaccion
        if (employee != null) {
            new ModificateEmployee(employee).execute();
        }
        if (schedule != null) {
            new ModificateSchedule(schedule).execute();
        }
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
