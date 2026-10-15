package ips.clubmanagement.model.service.incident.impl;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.db.tdg.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.IncidentGateway.IncidentDto;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.commands.*;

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
    public List<IncidentDto> findIncidentsCreatedBy(int employeeId) {
        return new FindIncidentsCreatedBy(employeeId).execute();
    }

    @Override
    public List<Facility> findAllFacilities() {
        return new FindAllFacilities().execute();
    }

    @Override
    public List<IncidentDto> findIncidentsAssignedTo(int employeeId) {
        return new FindIncidentsAssignedTo(employeeId).execute();
    }

    @Override
    public void closeIncident(int incidentId, int employeeId, String resolution) {
        new CloseIncident(incidentId, employeeId, resolution).execute();
    }

    @Override
    public void requestIncidentDetails(int incidentId, int employeeId, String message) {
        new RequestIncidentDetails(incidentId, employeeId, message).execute();
    }

    @Override
    public List<IncidentHistoryDto> findIncidentHistory(int incidentId, int employeeId) {
        return new FindIncidentHistory(incidentId, employeeId).execute();
    }

    @Override
    public List<IncidentCommentDto> findIncidentComments(int incidentId, int employeeId) {
        return new FindIncidentComments(incidentId, employeeId).execute();
    }
}