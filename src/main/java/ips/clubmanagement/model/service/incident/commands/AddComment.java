
package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentChangeType;
import ips.clubmanagement.model.entity.incident.IncidentStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.IncidentNotificationPublisher;

public class AddComment implements Command<Void> {

    private final int incidentId;
    private final int employeeId;
    private final String comment;

    // Gateways
    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentCommentGateway comments =
            Factories.persistence.createIncidentCommentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    private final IncidentNotificationPublisher notifications =
            new IncidentNotificationPublisher();

    public AddComment(
            int incidentId,
            int employeeId,
            String comment) {

        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.comment = comment;
    }

    @Override
    public Void execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // 1. Comprobar que pertenece a la incidencia
        String status = incidents.findStatusIfCreator(
                incidentId,
                employeeId,
                conn
        );

        if (status == null) {
            throw new IllegalArgumentException(
                    "Incident does not exist or was not created by this employee");
        }

        // 2. Guardar comentario
        comments.add(
                incidentId,
                employeeId,
                comment,
                conn
        );

        // 3. Comprobar si debemos cambiar el estado
        boolean statusChanged =
                IncidentStatus.PENDING_REPLY.name().equals(status);

        if (statusChanged) {

            incidents.setAssigned(
                    incidentId,
                    conn
            );

            // Registrar cambio de estado
            history.add(
                    incidentId,
                    employeeId,
                    IncidentChangeType.STATUS.name(),
                    IncidentStatus.PENDING_REPLY.name(),
                    IncidentStatus.ASSIGNED.name(),
                    conn
            );
        }

        // 4. Notificar a los participantes
        notifications.notifyParticipants(
                incidentId,
                employeeId,
                true,
                statusChanged
                        ? "STATUS_CHANGE"
                        : "COMMENT",
                statusChanged
                        ? "Nueva respuesta en la incidencia #"
                        + incidentId
                        + ". Estado actualizado a ASSIGNED."
                        : "Nuevo comentario en la incidencia #"
                        + incidentId,
                conn
        );

        return null;
    }

    private void checkParams() {

        if (incidentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid incident id");
        }

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "Comment cannot be empty");
        }
    }
}
