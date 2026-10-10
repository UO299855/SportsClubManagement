package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.persistence.incident.IncidentGateway;

public class AddComment {
    private final int incidentId;
    private final int employeeId;
    private final String comment;

    public AddComment(int incidentId, int employeeId, String comment) {
        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.comment = comment;
    }

    public void execute() {
        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException("Comment cannot be empty");
        }
        IncidentGateway incidents = Factories.persistence.forIncident();
        String status = incidents.findStatusIfCreator(incidentId, employeeId);
        if (status == null) {
            throw new IllegalArgumentException("Incident does not exist or was not created by this employee");
        }
        Factories.persistence.forIncidentComment().add(incidentId, employeeId, comment);
        if (IncidentStatus.PENDING_REPLY.name().equals(status)) {
            incidents.setAssigned(incidentId);
            Factories.persistence.forIncidentHistory().add(incidentId, employeeId,
                    IncidentChangeType.STATUS.name(), IncidentStatus.PENDING_REPLY.name(),
                    IncidentStatus.ASSIGNED.name());
        }
    }
}
