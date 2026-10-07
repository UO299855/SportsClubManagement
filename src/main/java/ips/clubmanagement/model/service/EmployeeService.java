package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;

import java.util.List;

public interface EmployeeService {

    List<Employee> findAllEmployees();
    void AddEmployee(EmployeeDto dto);
    void ModificateEmployee(EmployeeDto dto);
    void DeleteEmployee(EmployeeDto dto);

    public class EmployeeDto{
        public Integer id;
        public String name;
        public Role role;
        public boolean active;
        public int vacationDays;
        public int personalLeaveDays;
        public Team team;
        public Schedule schedule; // como vamos a implementar esto, si el schedule tiene cmoo atributo al employee y no al reves??
    }

}
