package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;

import java.util.List;

public interface EmployeeService {

    public List<Employee> findAllEmployees();

    public void AddEmployee(EmployeeDto dto);

    public void ModificateEmployee(EmployeeDto dto);

    public void DeleteEmployee(EmployeeDto dto);





    public class EmployeeDto{
        public Integer id;
        public String name;
        public Role role;
        public boolean active;
        public int vacationDays;
        public int personalLeaveDays;
        public Team team;
    }

}
