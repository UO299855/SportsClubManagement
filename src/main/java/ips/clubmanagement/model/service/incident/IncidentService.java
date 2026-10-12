package ips.clubmanagement.model.service.incident;


import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;

import java.util.List;

public interface IncidentService {

    int createIncident(int creatorId, int facilityId, IncidentType type, String description);
    void addComment(int incidentId, int employeeId, String comment);

    List<Object[]> findIncidentsCreatedBy(int employeeId);

    List<Facility> findAllFacilities();
}
