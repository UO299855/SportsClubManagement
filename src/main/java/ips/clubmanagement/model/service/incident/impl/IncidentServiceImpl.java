package ips.clubmanagement.model.service.incident.impl;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.commands.AddComment;
import ips.clubmanagement.model.service.incident.commands.CreateIncident;
import ips.clubmanagement.model.service.incident.commands.FindAllFacilities;
import ips.clubmanagement.model.service.incident.commands.FindIncidentsCreatedBy;

import java.util.List;

public class IncidentServiceImpl implements IncidentService {

    @Override
    public int createIncident(int creatorId, int facilityId, IncidentType type, String description) {
        return new CreateIncident(creatorId, facilityId, type, description).execute();
    }

    @Override
    public void addComment(int incidentId, int employeeId, String comment) {
        new AddComment(incidentId, employeeId, comment).execute();
    }

    @Override
    public List<Object[]> findIncidentsCreatedBy(int employeeId) {
        return new FindIncidentsCreatedBy(employeeId).execute();
    }

    @Override
    public List<Facility> findAllFacilities() {
        return new FindAllFacilities().execute();
    }
}
