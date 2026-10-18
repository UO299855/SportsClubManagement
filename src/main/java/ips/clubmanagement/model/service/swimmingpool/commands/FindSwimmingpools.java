package ips.clubmanagement.model.service.swimmingpool.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Team;

import java.util.List;

public class FindSwimmingpools {
    private final Integer teamId;
    public FindSwimmingpools(Team team) {
        if(team == null) {
            throw new IllegalArgumentException("El equipo no puede ser nulo.");
        }
        if (team.getId() == null) {
            throw new IllegalArgumentException("El equipo debe tener un ID válido.");
        }
        this.teamId = team.getId();
    }
    public List<Facility> execute() {
        List<Facility> facilities = Factories.service.createFacilityService().getAllFacilities();
        return facilities.stream()
                .filter(facility -> facility.getType() == FacilityType.POOL)
                .filter(facility -> facility.getTeam() != null)
                .filter(facility -> facility.getTeam().getId().equals(teamId))
                .toList();
    }
}
