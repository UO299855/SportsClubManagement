
package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentChangeType;
import ips.clubmanagement.model.entity.incident.IncidentStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.IncidentNotificationPublisher;

public class CloseIncident implements Command<Void> {

    private final int incidentId;
    private final int employeeId;
    private final String resolution;

    // Gateways
    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentCommentGateway comments =
            Factories.persistence.createIncidentCommentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    private final IncidentNotificationPublisher notifications =
            new IncidentNotificationPublisher();

    public CloseIncident(
            int incidentId,
            int employeeId,
            String resolution) {

        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.resolution = resolution;
    }

    @Override
    public Void execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // 1. Comprobar que esta asignada al empleado
        String status = incidents.findStatusIfAssignee(
                incidentId,
                employeeId,
                conn
        );

        if (status == null) {
            throw new IllegalArgumentException(
                    "Incident does not exist or is not assigned to this employee");
        }

        // 2. Solo se pueden cerrar incidencias ASSIGNED
        if (!IncidentStatus.ASSIGNED.name().equals(status)) {
            throw new IllegalStateException(
                    "Only assigned incidents can be closed");
        }

        // 3. Cambiar estado a CLOSED
        int updated = incidents.updateStatusIfAssigned(
                incidentId,
                employeeId,
                IncidentStatus.CLOSED.name(),
                conn
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Incident could not be closed because its state or assignee changed");
        }

        // 4. Guardar comentario con la resolucion
        comments.add(
                incidentId,
                employeeId,
                resolution.trim(),
                conn
        );

        // 5. Registrar cambio de estado
        history.add(
                incidentId,
                employeeId,
                IncidentChangeType.STATUS.name(),
                IncidentStatus.ASSIGNED.name(),
                IncidentStatus.CLOSED.name(),
                conn
        );

        // 6. Notificar el cierre a los participantes
        notifications.notifyParticipants(
                incidentId,
                employeeId,
                false,
                "STATUS_CHANGE",
                "La incidencia #" + incidentId
                        + " ha sido cerrada.",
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

        if (resolution == null || resolution.isBlank()) {
            throw new IllegalArgumentException(
                    "Resolution cannot be empty");
        }
    }
}
