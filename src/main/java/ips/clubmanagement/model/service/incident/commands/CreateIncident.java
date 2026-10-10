package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.persistence.employee.EmployeeGateway;
import ips.clubmanagement.persistence.incident.IncidentGateway;
import ips.clubmanagement.persistence.incidenthistory.IncidentHistoryGateway;

public class CreateIncident {
    private final int creatorId;
    private final int facilityId;
    private final IncidentType type;
    private final String description;

    public CreateIncident(int creatorId, int facilityId, IncidentType type, String description) {
        this.creatorId = creatorId;
        this.facilityId = facilityId;
        this.type = type;
        this.description = description;
    }

    public int execute() {
        if (creatorId <= 0) {
            throw new IllegalArgumentException("Invalid creator id");
        }
        if (facilityId <= 0) {
            throw new IllegalArgumentException("Invalid facility id");
        }
        if (type == null) {
            throw new IllegalArgumentException("Incident type cannot be null");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description cannot be empty");
        }

        EmployeeGateway employees = Factories.persistence.forEmployee();
        if (!employees.existsActive(creatorId)) {
            throw new IllegalArgumentException("Employee does not exist or is inactive");
        }
        if (!Factories.persistence.forFacility().exists(facilityId)) {
            throw new IllegalArgumentException("Facility does not exist");
        }

        IncidentGateway incidents = Factories.persistence.forIncident();
        Integer existingId = incidents.findExisting(facilityId, type);
        if (existingId != null) {
            Factories.persistence.forIncidentComment().add(existingId, creatorId, description);
            return existingId;
        }

        int assignedId = employees.findLeastBusyEmployee();
        int incidentId = incidents.add(creatorId, facilityId, type, description);
        incidents.assign(incidentId, assignedId);

        IncidentHistoryGateway history = Factories.persistence.forIncidentHistory();
        history.add(incidentId, null, IncidentChangeType.ASSIGNMENT.name(),
                null, String.valueOf(assignedId));
        history.add(incidentId, null, IncidentChangeType.STATUS.name(),
                IncidentStatus.OPEN.name(), IncidentStatus.ASSIGNED.name());
        return incidentId;
    }
}
