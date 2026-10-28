package ips.clubmanagement.model.service.incident;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.factory.Factories;

public class IncidentNotificationPublisher {

    private final NotificationGateway notifications =
            Factories.persistence.createNotificationGateway();

    // Notificar a un empleado concreto
    public void notifyEmployee(
            Integer recipientId,
            int incidentId,
            Integer actorId,
            String type,
            String message,
            Connection conn) throws PersistenceException {

        if (recipientId == null) {
            return;
        }

        // No notificamos al autor de la acción
        if (recipientId.equals(actorId)) {
            return;
        }

        notifications.add(
                recipientId,
                incidentId,
                actorId,
                type,
                message,
                conn
        );
    }

    // Notificar a los participantes de una incidencia
    public void notifyParticipants(
            int incidentId,
            int actorId,
            boolean includeAssignee,
            String type,
            String message,
            Connection conn) throws PersistenceException {

        var recipients = notifications.findParticipants(
                incidentId,
                includeAssignee,
                conn
        );

        for (Integer recipientId : recipients) {
            notifyEmployee(
                    recipientId,
                    incidentId,
                    actorId,
                    type,
                    message,
                    conn
            );
        }
    }
}
