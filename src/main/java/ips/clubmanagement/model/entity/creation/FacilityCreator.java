package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.facility.FacilityGateway.FacilityDto;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Team;

public class FacilityCreator {

    public static Facility createFacility(FacilityDto dto) {
        Facility facility = createWithoutTeam(dto);
        facility.setTeam(TeamCreator.fromFacility(dto));
        return facility;
    }

    public static Facility createFacility(FacilityDto dto, Team team) {
        Facility facility = createWithoutTeam(dto);
        facility.setTeam(team);
        return facility;
    }

    private static Facility createWithoutTeam(FacilityDto dto) {
        Facility facility = new Facility();
        facility.setId(dto.id());
        facility.setName(dto.name());
        facility.setAlias(dto.alias());
        facility.setType(FacilityType.fromString(dto.type()));
        facility.setCapacity(dto.capacity());
        return facility;
    }


}
