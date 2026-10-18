package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;

public class AddComment implements Command<Void> {

    private final int incidentId;
    private final int employeeId;
    private final String comment;

    // Gateways
    private final IncidentGateway incidents = Factories.persistence.createIncidentGateway();

    private final IncidentCommentGateway comments = Factories.persistence.createIncidentCommentGateway();

    private final IncidentHistoryGateway history = Factories.persistence.createIncidentHistoryGateway();

    public AddComment(int incidentId, int employeeId, String comment) {
        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.comment = comment;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        checkParams();

        String status = incidents.findStatusIfCreator(incidentId,
                        employeeId,
                        conn);

        if (status == null) {
            throw new IllegalArgumentException(
                    "Incident does not exist or was not created by this employee"
            );
        }

        comments.add(incidentId, employeeId, comment, conn);

        if (IncidentStatus.PENDING_REPLY.name().equals(status)) {

            incidents.setAssigned(incidentId, conn);

            history.add(incidentId,
                    employeeId, IncidentChangeType.STATUS.name(),
                    IncidentStatus.PENDING_REPLY.name(),
                    IncidentStatus.ASSIGNED.name(),
                    conn
            );
        }

        return null;
    }

    private void checkParams() {
        if (incidentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid incident id"
            );
        }

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id"
            );
        }

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "Comment cannot be empty"
            );
        }
    }
}
