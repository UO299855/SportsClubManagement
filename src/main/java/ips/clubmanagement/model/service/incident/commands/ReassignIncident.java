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
    private final int newEmployeeId;

    // Gateways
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
            int newEmployeeId) {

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
                                "Administrator does not exist or is inactive"));

        if (!Role.ADMIN.name().equals(admin.role())) {
            throw new IllegalArgumentException(
                    "Employee is not an administrator");
        }

        // 2. Recuperar la incidencia
        var incident = incidents.findById(incidentId, conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Incident does not exist"));

        // 3. Comprobar el estado de la incidencia
        String status = incident.status();

        if (!IncidentStatus.OPEN.name().equals(status)
                && !IncidentStatus.ASSIGNED.name().equals(status)
                && !IncidentStatus.PENDING_REPLY.name().equals(status)) {

            throw new IllegalStateException(
                    "Incident cannot be reassigned in this state");
        }


        // 4. Comprobar que el nuevo empleado existe y esta activo
        var newEmployee = employees.findById(newEmployeeId, conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "New employee does not exist or is inactive"));

        // 5. Recuperar la instalacion de la incidencia
        var facility = facilities.findById(
                        incident.facilityId(), conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Facility does not exist"));

        // 6. Comprobar que pertenece al mismo equipo
        if (newEmployee.teamId() == null
                || !newEmployee.teamId().equals(facility.teamId())) {

            throw new IllegalArgumentException(
                    "Employee does not belong to the incident team");
        }

        // 7. No se puede reasignar al mismo empleado
        Integer previousEmployeeId = incident.assigneeId();

        if (Objects.equals(previousEmployeeId, newEmployeeId)) {
            throw new IllegalArgumentException(
                    "Incident is already assigned to this employee");
        }

        // 8. Reasignar sin modificar el estado
        int updated = incidents.reassign(
                incidentId,
                newEmployeeId,
                previousEmployeeId,
                conn
        );

        if (updated != 1) {
            throw new IllegalStateException(
                    "Incident could not be reassigned because it changed");
        }

        // 9. Registrar la reasignacion en el historial
        history.add(
                incidentId,
                adminId,
                IncidentChangeType.REASSIGNMENT.name(),
                previousEmployeeId == null
                        ? null
                        : String.valueOf(previousEmployeeId),
                String.valueOf(newEmployeeId),
                conn
        );

        // 10. Notificar al nuevo responsable
        notifications.notifyEmployee(
                newEmployeeId,
                incidentId,
                adminId,
                "REASSIGNMENT",
                "Se te ha reasignado la incidencia #" + incidentId,
                conn
        );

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

        if (newEmployeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }
    }
}
