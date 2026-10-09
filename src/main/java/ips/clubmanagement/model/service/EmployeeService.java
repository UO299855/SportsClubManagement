package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface EmployeeService {

    public List<Employee> findAllEmployees();
    public Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork);
}