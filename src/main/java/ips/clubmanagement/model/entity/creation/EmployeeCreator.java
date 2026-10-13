package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;

import java.util.*;

public class EmployeeCreator {

    public static Employee createEmployee(EmployeeDto dto) {
        Employee employee = createWitoutTeam(dto);
        employee.setTeam(TeamBuilder.fromEmployee(dto));
        return employee;
    }

    public static Employee createEmployee(EmployeeDto dto, Team team) {
        Employee employee = createWitoutTeam(dto);
        employee.setTeam(team);
        return employee;
    }

    //Es el usado en la creacion de un empleado desde el dto, de primeras nunca tiene un equipo asignado (team==null)
    public static Employee createWitoutTeam(EmployeeDto dto) {
        Employee employee = new Employee();
        employee.setName(dto.name());
        employee.setActive(dto.isActive());
        employee.setId(dto.id());
        employee.setPersonalLeaveDays(dto.personalLeaveDays());
        employee.setVacationDays(dto.vacationDays());
        employee.setRole(Role.valueOf(dto.role()));
        return employee;
    }


}
