package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;

import java.util.List;

public interface EmployeeService {

    public List<Employee> findAllEmployees();

    void addEmployee(Employee employee, Schedule schedule);
}
