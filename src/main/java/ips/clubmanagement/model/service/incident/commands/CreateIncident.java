
package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentChangeType;
import ips.clubmanagement.model.entity.incident.IncidentStatus;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.IncidentNotificationPublisher;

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

    private final IncidentNotificationPublisher notifications =
            new IncidentNotificationPublisher();

    public CreateIncident(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description) {

        this.creatorId = creatorId;
        this.facilityId = facilityId;
        this.type = type;
        this.description = description;
    }

    @Override
    public Integer execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // 1. Comprobar empleado activo
        if (!employees.existsActive(creatorId, conn)) {
            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive");
        }

        // 2. Comprobar instalacion
        if (!facilities.exists(facilityId, conn)) {
            throw new IllegalArgumentException(
                    "Facility does not exist");
        }

        // 3. Buscar incidencia existente
        Integer existingId =
                incidents.findExisting(facilityId, type, conn);

        if (existingId != null) {

            // Añadir empleado como comunicante
            incidents.addReporter(
                    existingId,
                    creatorId,
                    conn
            );

            // Registrar su comentario
            comments.add(
                    existingId,
                    creatorId,
                    description,
                    conn
            );

            duplicate = true;

            // Notificar a los participantes
            notifications.notifyParticipants(
                    existingId,
                    creatorId,
                    true,
                    "COMMENT",
                    "Otro empleado ha comunicado la incidencia #"
                            + existingId,
                    conn
            );

            return existingId;
        }

        // 4. Seleccionar responsable automaticamente
        int assignedId =
                employees.findLeastBusyEmployee(facilityId, conn);

        // 5. Crear incidencia
        int incidentId = incidents.add(
                creatorId,
                facilityId,
                type,
                description,
                conn
        );

        // 6. Asignar empleado responsable
        incidents.assign(
                incidentId,
                assignedId,
                conn
        );

        // 7. Registrar asignacion en el historial
        history.add(
                incidentId,
                null,
                IncidentChangeType.ASSIGNMENT.name(),
                null,
                String.valueOf(assignedId),
                conn
        );

        // 8. Registrar cambio de estado
        history.add(
                incidentId,
                null,
                IncidentChangeType.STATUS.name(),
                IncidentStatus.OPEN.name(),
                IncidentStatus.ASSIGNED.name(),
                conn
        );

        // 9. Notificar al responsable asignado
        notifications.notifyEmployee(
                assignedId,
                incidentId,
                creatorId,
                "ASSIGNMENT",
                "Se te ha asignado la nueva incidencia #"
                        + incidentId,
                conn
        );

        return incidentId;
    }

    public boolean wasDuplicate() {
        return duplicate;
    }

    private void checkParams() {

        if (creatorId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid creator id");
        }

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid facility id");
        }

        if (type == null) {
            throw new IllegalArgumentException(
                    "Incident type cannot be null");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "Description cannot be empty");
        }
    }
}
