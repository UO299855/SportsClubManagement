package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;

public class CreateIncident implements Command<Integer> {

    private final int creatorId;
    private final int facilityId;
    private final IncidentType type;
    private final String description;
    private boolean duplicate;

    // Gateways
    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentCommentGateway comments =
            Factories.persistence.createIncidentCommentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    public CreateIncident(int creatorId, int facilityId,
                          IncidentType type,
                          String description) {

        this.creatorId = creatorId;
        this.facilityId = facilityId;
        this.type = type;
        this.description = description;
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        checkParams();

        if (!employees.existsActive(creatorId, conn)) {
            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive"
            );
        }

        if (!facilities.exists(facilityId, conn)) {
            throw new IllegalArgumentException(
                    "Facility does not exist"
            );
        }

        Integer existingId = incidents.findExisting(facilityId, type, conn);

        if (existingId != null) {
            incidents.addReporter(existingId, creatorId, conn);
            comments.add(existingId, creatorId, description, conn);
            duplicate = true;
            return existingId;
        }

        int assignedId = employees.findLeastBusyEmployee(facilityId, conn);

        int incidentId = incidents.add(creatorId, facilityId, type, description, conn);

        incidents.assign(incidentId, assignedId, conn);

        history.add(incidentId, null, IncidentChangeType.ASSIGNMENT.name(),
                null, String.valueOf(assignedId), conn);

        history.add(incidentId, null, IncidentChangeType.STATUS.name(),
                IncidentStatus.OPEN.name(),
                IncidentStatus.ASSIGNED.name(),
                conn);

        return incidentId;
    }

    public boolean wasDuplicate() {
        return duplicate;
    }

    private void checkParams(){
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
    }
}
