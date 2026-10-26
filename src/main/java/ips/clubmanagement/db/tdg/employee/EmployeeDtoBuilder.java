package ips.clubmanagement.db.tdg.employee;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;

public class EmployeeDtoBuilder {
    private Integer id;
    private String name;
    private String role;
    private Boolean isActive = true;
    private Integer vacationDays = 22;
    private Integer personalLeaveDays = 11;
    private Integer teamId;
    private String teamName;

    public EmployeeDtoBuilder(){}

    public EmployeeDtoBuilder(EmployeeDto dto) {
        if (dto != null) {
            this.id = dto.id();
            this.name = dto.name();
            this.role = dto.role();
            this.isActive = dto.isActive();
            this.vacationDays = dto.vacationDays();
            this.personalLeaveDays = dto.personalLeaveDays();
            this.teamId = dto.teamId();
        }
    }

    public EmployeeDtoBuilder withId(Integer id) {
        this.id = id;
        return this;
    }

    public EmployeeDtoBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public EmployeeDtoBuilder withRole(String role) {
        this.role = role;
        return this;
    }

    public EmployeeDtoBuilder withIsActive(Boolean isActive) {
        this.isActive = isActive;
        return this;
    }

    public EmployeeDtoBuilder withVacationDays(Integer vacationDays) {
        this.vacationDays = vacationDays;
        return this;
    }

    public EmployeeDtoBuilder withPersonalLeaveDays(Integer personalLeaveDays) {
        this.personalLeaveDays = personalLeaveDays;
        return this;
    }

    public EmployeeDtoBuilder withTeamId(Integer teamId) {
        this.teamId = teamId;
        return this;
    }

    public EmployeeDtoBuilder withTeamName(String teamName) {
        this.teamName = teamName;
        return this;
    }

    public EmployeeDto build() {
        return new EmployeeDto(id, name, role, isActive, vacationDays, personalLeaveDays, teamId, teamName);
    }
}