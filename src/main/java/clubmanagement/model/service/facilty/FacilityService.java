package clubmanagement.model.service.facilty;

import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.Team;

import java.util.List;
import java.util.Map;

public interface FacilityService {
    Map<Team, List<Facility>> getFacilitiesByTeam();
    Map<Team, List<Facility>> getFacilitiesByTeam(boolean keepNulls);
    List<Facility> getAllFacilities();
}
