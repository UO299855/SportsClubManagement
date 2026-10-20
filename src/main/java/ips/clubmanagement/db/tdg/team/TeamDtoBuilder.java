package ips.clubmanagement.db.tdg.team;

import ips.clubmanagement.db.tdg.team.TeamGateway.TeamDto;

public class TeamDtoBuilder {
    private Integer id;
    private String name;

    public TeamDtoBuilder withId(Integer id) {
        this.id = id;
        return this;
    }

    public TeamDtoBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public TeamDto build() {
        return new TeamDto(
                this.id,
                this.name
        );
    }
}
