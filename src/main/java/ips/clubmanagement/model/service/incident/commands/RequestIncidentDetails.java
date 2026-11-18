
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

public class RequestIncidentDetails implements Command<Void> {

    private final int incidentId;
    private final int employeeId;
    private final String message;

    // Gateways
    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentCommentGateway comments =
            Factories.persistence.createIncidentCommentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    private final IncidentNotificationPublisher notifications =
            new IncidentNotificationPublisher();

    public RequestIncidentDetails(
            int incidentId,
            int employeeId,
            String message) {

        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.message = message;
    }

    @Override
    public Void execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // 1. Comprobar que la incidencia esta asignada
        // al empleado que realiza la solicitud
        String status = incidents.findStatusIfAssignee(
                incidentId,
                employeeId,
                conn
        );

        if (status == null) {
            throw new IllegalArgumentException(
                    "Incident does not exist or is not assigned to this employee");
        }

        // 2. Solo se permiten incidencias ASSIGNED
        if (!IncidentStatus.ASSIGNED.name().equals(status)) {
            throw new IllegalStateException(
                    "Only assigned incidents can request details");
        }

        // 3. Cambiar estado a PENDING_REPLY
        int updated = incidents.updateStatusIfAssigned(
                incidentId,
                employeeId,
                IncidentStatus.PENDING_REPLY.name(),
                conn
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Incident could not request details because its state or assignee changed");
        }

        // 4. Guardar comentario con la solicitud
        comments.add(
                incidentId,
                employeeId,
                message.trim(),
                conn
        );

        // 5. Registrar cambio de estado en el historial
        history.add(
                incidentId,
                employeeId,
                IncidentChangeType.STATUS.name(),
                IncidentStatus.ASSIGNED.name(),
                IncidentStatus.PENDING_REPLY.name(),
                conn
        );

        // 6. Notificar al creador y otros comunicantes
        notifications.notifyParticipants(
                incidentId,
                employeeId,
                false,
                "DETAIL_REQUEST",
                "Se han solicitado mas detalles para la incidencia #"
                        + incidentId
                        + ". Estado: PENDING_REPLY.",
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

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException(
                    "Details cannot be empty");
        }
    }
}
