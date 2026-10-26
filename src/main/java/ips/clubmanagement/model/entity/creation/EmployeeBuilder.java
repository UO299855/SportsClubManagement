
package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;

public class EmployeeBuilder {

    public static Employee createEmployee(EmployeeDto dto) {
        Employee employee = createWithoutTeam(dto);
        employee.setTeam(TeamBuilder.fromEmployee(dto));
        return employee;
    }

    public static Employee createEmployee(EmployeeDto dto, Team team) {
        Employee employee = createWithoutTeam(dto);
        employee.setTeam(team);
        return employee;
    }

    public static Employee createWithoutTeam(EmployeeDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException();
        }

        return new EmployeeBuilder()
                .withId(dto.id())
                .withName(dto.name())
                .withRole(Role.valueOf(dto.role()))
                .withActive(dto.isActive())
                .withVacationDays(dto.vacationDays())
                .withPersonalLeaveDays(dto.personalLeaveDays())
                .build();
    }

    private Integer id;
    private String name;
    private Role role;
    private boolean active;
    private int vacationDays;
    private int personalLeaveDays;
    private Team team;

    public EmployeeBuilder withId(int id) {
        this.id = id;
        return this;
    }

    public EmployeeBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public EmployeeBuilder withRole(Role role) {
        this.role = role;
        return this;
    }

    public EmployeeBuilder withActive(boolean active) {
        this.active = active;
        return this;
    }

    public EmployeeBuilder withVacationDays(int vacationDays) {
        this.vacationDays = vacationDays;
        return this;
    }

    public EmployeeBuilder withPersonalLeaveDays(int personalLeaveDays) {
        this.personalLeaveDays = personalLeaveDays;
        return this;
    }

    public EmployeeBuilder withTeam(Team team) {
        this.team = team;
        return this;
    }

    public Employee build() {
        if (id == null || name == null || role == null) {
            throw new IllegalArgumentException();
        }

        Employee employee = new Employee();
        employee.setId(id);
        employee.setName(name);
        employee.setRole(role);
        employee.setActive(active);
        employee.setVacationDays(vacationDays);
        employee.setPersonalLeaveDays(personalLeaveDays);
        employee.setTeam(team);
        return employee;
    }
}
