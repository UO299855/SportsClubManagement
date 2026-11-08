package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;
import java.util.Objects;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.incident.IncidentNotificationPublisher;

public class ReassignIncident implements Command<Void> {

    private final int adminId;
    private final int incidentId;

    // Puede ser null para quitar el responsable
    private final Integer newEmployeeId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    private final IncidentNotificationPublisher notifications =
            new IncidentNotificationPublisher();

    public ReassignIncident(
            int adminId,
            int incidentId,
            Integer newEmployeeId) {

        this.adminId = adminId;
        this.incidentId = incidentId;
        this.newEmployeeId = newEmployeeId;
    }

    @Override
    public Void execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // 1. Comprobar que existe un administrador activo
        var admin = employees.findById(adminId, conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Administrator does not exist"));

        if (!Boolean.TRUE.equals(admin.isActive())
                || !Role.ADMIN.name().equals(admin.role())) {

            throw new IllegalArgumentException(
                    "Employee is not an active administrator");
        }

        // 2. Recuperar la incidencia
        var incident = incidents.findById(incidentId, conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Incident does not exist"));

        // 3. Comprobar que su estado permite reasignar
        String status = incident.status();

        if (!IncidentStatus.OPEN.name().equals(status)
                && !IncidentStatus.ASSIGNED.name().equals(status)
                && !IncidentStatus.PENDING_REPLY.name().equals(status)) {

            throw new IllegalStateException(
                    "Incident cannot be reassigned in this state");
        }

        // 4. Responsable actual
        Integer previousEmployeeId = incident.assigneeId();

        // No tiene sentido quitar un responsable
        // si la incidencia ya está sin asignar
        if (newEmployeeId == null
                && previousEmployeeId == null) {

            throw new IllegalArgumentException(
                    "Incident has no assigned employee");
        }

        // 5. No se puede asignar al mismo empleado
        if (Objects.equals(previousEmployeeId, newEmployeeId)) {

            throw new IllegalArgumentException(
                    "Incident is already assigned to this employee");
        }

        // 6. Si se elige un empleado, validar sus datos
        if (newEmployeeId != null) {

            var newEmployee = employees
                    .findById(newEmployeeId, conn)
                    .orElseThrow(() ->
                            new IllegalArgumentException(
                                    "New employee does not exist"));

            if (!Boolean.TRUE.equals(newEmployee.isActive())) {
                throw new IllegalArgumentException(
                        "New employee is not active");
            }

            // Recuperar la instalación de la incidencia
            var facility = facilities.findById(
                    incident.facilityId(),
                    conn
            ).orElseThrow(() ->
                    new IllegalArgumentException(
                            "Facility does not exist"));

            // El nuevo responsable debe ser del mismo equipo
            if (newEmployee.teamId() == null
                    || !newEmployee.teamId()
                    .equals(facility.teamId())) {

                throw new IllegalArgumentException(
                        "Employee does not belong to the incident team");
            }
        }

        // 7. Cambiar responsable.
        // Si newEmployeeId es null, queda sin asignar.
        // El estado de la incidencia se modifica a OPEN si queda sin reasignar

        // Si quitamos el responsable, pasa a OPEN.
        // Si asignamos otro empleado, conserva su estado.
        String newStatus = newEmployeeId == null
                ? IncidentStatus.OPEN.name()
                : status;

        // Actualizar responsable y estado
        int updated = incidents.reassign(
                incidentId,
                newEmployeeId,
                newStatus,
                status,
                conn
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Incident could not be reassigned because it changed");
        }


        // 8. Registrar el cambio en el historial
        history.add(
                incidentId,
                adminId,
                IncidentChangeType.REASSIGNMENT.name(),
                previousEmployeeId == null
                        ? null
                        : String.valueOf(previousEmployeeId),
                newEmployeeId == null
                        ? null
                        : String.valueOf(newEmployeeId),
                conn
        );


        // Registrar el cambio de estado cuando se quita el responsable
        if (newEmployeeId == null
                && !IncidentStatus.OPEN.name().equals(status)) {

            history.add(
                    incidentId,
                    adminId,
                    IncidentChangeType.STATUS.name(),
                    status,
                    IncidentStatus.OPEN.name(),
                    conn
            );
        }


        // 9. Notificar únicamente si hay nuevo responsable
        if (newEmployeeId != null) {

            notifications.notifyEmployee(
                    newEmployeeId,
                    incidentId,
                    adminId,
                    "REASSIGNMENT",
                    "Se te ha reasignado la incidencia #"
                            + incidentId,
                    conn
            );
        }

        return null;
    }

    private void checkParams() {

        if (adminId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid administrator id");
        }

        if (incidentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid incident id");
        }

        // null está permitido para quitar el responsable
        if (newEmployeeId != null && newEmployeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }
    }
}
