package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentStatus;
import ips.clubmanagement.model.service.command.Command;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public record IssueRepairOrder(int incidentId, int employeeId, LocalDateTime startsAt, BigDecimal estimatedPersonHours)
        implements Command<Integer> {
    public IssueRepairOrder(int incidentId, int employeeId, BigDecimal estimatedPersonHours) {
        this(incidentId, employeeId, LocalDateTime.now().plusMinutes(1), estimatedPersonHours);
    }

    public IssueRepairOrder {
        if (incidentId <= 0 || employeeId <= 0) {
            throw new IllegalArgumentException("La incidencia y el empleado deben tener identificadores válidos.");
        }
        if (startsAt == null) {
            throw new IllegalArgumentException("La fecha y hora de inicio son obligatorias.");
        }
        startsAt = startsAt.truncatedTo(ChronoUnit.MICROS);
        if (!startsAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("El inicio de la reparación debe ser posterior al momento actual.");
        }
        if (estimatedPersonHours == null || estimatedPersonHours.signum() <= 0
                || estimatedPersonHours.stripTrailingZeros().scale() > 2
                || estimatedPersonHours.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("La estimación debe ser positiva y representable como DECIMAL(10,2).");
        }
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        var incidents = Factories.persistence.createIncidentGateway();
        var incident = incidents.findById(incidentId, conn)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La incidencia no existe o no está asignada a este empleado."));
        int facilityId = incident.facilityId();
        if (!Factories.persistence.createCourseGateway().lockFacility(facilityId, conn)) {
            throw new IllegalStateException("La instalación de la incidencia no existe.");
        }
        String status = incidents.lockStatusIfAssignee(incidentId, employeeId, conn);
        if (status == null) {
            throw new IllegalArgumentException("La incidencia no existe o no está asignada a este empleado.");
        }
        if (incidents.findById(incidentId, conn).orElseThrow().facilityId() != facilityId) {
            throw new IllegalStateException("La instalación de la incidencia ha cambiado.");
        }
        if (!IncidentStatus.ASSIGNED.name().equals(status) && !IncidentStatus.PENDING_REPLY.name().equals(status)) {
            throw new IllegalStateException("La incidencia debe estar asignada o pendiente de respuesta.");
        }
        if (!startsAt.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("El inicio de la reparación debe ser posterior al momento actual.");
        }
        var orders = Factories.persistence.createRepairOrderGateway();
        if (!orders.findOpenByIncident(incidentId, conn).isEmpty()) {
            throw new IllegalStateException("La incidencia ya tiene una orden de reparación abierta.");
        }
        LocalDateTime estimatedEndAt = RepairSchedule.estimatedEnd(startsAt, estimatedPersonHours);
        int orderId = orders.add(incidentId, employeeId, startsAt, estimatedEndAt, estimatedPersonHours, conn);
        new CancelRepairActivities(orderId, facilityId, startsAt, estimatedEndAt).execute(conn);
        return orderId;
    }
}
