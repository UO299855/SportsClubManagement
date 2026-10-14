package ips.clubmanagement.model.service.incident;


import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;

import java.util.List;

public interface IncidentService {

    int createIncident(int creatorId, int facilityId, IncidentType type, String description);
    void addComment(int incidentId, int employeeId, String comment);

    List<Object[]> findIncidentsCreatedBy(int employeeId);

    List<Facility> findAllFacilities();

    List<Object[]> findIncidentsAssignedTo(int employeeId);
    void closeIncident(int incidentId, int employeeId, String resolution);
    void requestIncidentDetails(int incidentId, int employeeId, String message);
    List<Object[]> findIncidentHistory(int incidentId, int employeeId);
    List<Object[]> findIncidentComments(int incidentId, int employeeId);
}
