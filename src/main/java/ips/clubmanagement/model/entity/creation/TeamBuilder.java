package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.FacilityGateway;
import ips.clubmanagement.db.tdg.TeamGateway.TeamDto;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;


public class TeamBuilder {

    public static Team createTeam(TeamDto dto) {
        Team team = new Team();
        team.setId(dto.id());
        team.setName(dto.name());
        return team;
    }

    public static Team fromFacility(FacilityGateway.FacilityDto dto) {
        if(dto.teamId() == null) return null;
        return new TeamBuilder().withId(dto.teamId()).withName(dto.teamName()).build();
    }

    public static Team fromEmployee(EmployeeGateway.EmployeeDto dto) {
        if(dto.teamId() == null) return null;
        return new TeamBuilder().withId(dto.teamId()).withName(dto.teamName()).build();
    }

    private String name;
    private Integer id;

    public TeamBuilder withId(int id) {
        this.id  = id;
        return this;
    }

    public TeamBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public Team build() {
        if(this.id == null || this.name == null) throw new IllegalArgumentException();
        Team team = new Team();
        team.setName(this.name);
        team.setId(this.id);
        return team;
    }
}