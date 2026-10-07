package ips.clubmanagement.model.entity;

import java.util.Objects;

public class Employee {

    private Integer id;
    private String name;
    private Role role;
    private boolean active;
    private int vacationDays;
    private int personalLeaveDays;
    private Team team;

    public Employee() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public int getVacationDays() {
        return vacationDays;
    }

    public void setVacationDays(int vacationDays) {
        this.vacationDays = vacationDays;
    }

    public int getPersonalLeaveDays() {
        return personalLeaveDays;
    }

    public void setPersonalLeaveDays(int personalLeaveDays) {
        this.personalLeaveDays = personalLeaveDays;
    }

    public Team getTeam() {
        return team;
    }

    public void setTeam(Team team) {
        this.team = team;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Employee other = (Employee) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Employee{" +
                "id=" + id +
                ", name='" + name + "'" +
                ", role=" + role +
                ", active=" + active +
                ", vacationDays=" + vacationDays +
                ", personalLeaveDays=" + personalLeaveDays +
                "}";
    }
}
