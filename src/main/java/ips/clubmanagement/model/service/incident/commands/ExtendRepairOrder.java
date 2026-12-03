package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;

public record ExtendRepairOrder(int repairOrderId, int employeeId, BigDecimal additionalPersonHours)
        implements Command<Integer> {

    public ExtendRepairOrder {
        if (repairOrderId <= 0 || employeeId <= 0) {
            throw new IllegalArgumentException("La orden y el empleado deben tener identificadores válidos.");
        }
        if (additionalPersonHours == null || additionalPersonHours.signum() <= 0
                || additionalPersonHours.stripTrailingZeros().scale() > 2
                || additionalPersonHours.compareTo(new BigDecimal("99999999.99")) > 0) {
            throw new IllegalArgumentException("La ampliación debe ser positiva y representable como DECIMAL(10,2).");
        }
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        var orders = Factories.persistence.createRepairOrderGateway();
        Integer facilityId = orders.findFacilityId(repairOrderId, conn);
        if (facilityId == null) {
            throw new IllegalArgumentException("La orden de reparación no existe.");
        }
        if (!Factories.persistence.createCourseGateway().lockFacility(facilityId, conn)) {
            throw new IllegalStateException("La instalación de la incidencia no existe.");
        }
        Integer incidentId = orders.findIncidentId(repairOrderId, conn);
        if (incidentId == null || Factories.persistence.createIncidentGateway()
                .lockStatusIfAssignee(incidentId, employeeId, conn) == null) {
            throw new IllegalArgumentException("La incidencia no está asignada a este empleado.");
        }
        String status = orders.lockStatus(repairOrderId, conn);
        if (status == null) {
            throw new IllegalArgumentException("La orden de reparación no existe.");
        }
        if (!"OPEN".equals(status)) {
            throw new IllegalStateException("La orden de reparación debe estar abierta.");
        }
        if (!facilityId.equals(orders.findFacilityId(repairOrderId, conn))
                || !incidentId.equals(orders.findIncidentId(repairOrderId, conn))) {
            throw new IllegalStateException("La instalación de la incidencia ha cambiado.");
        }
        var previous = orders.findEstimate(repairOrderId, conn);
        LocalDateTime previousEnd = previous.estimatedEndAt() == null
                ? RepairSchedule.estimatedEnd(previous.startsAt(), previous.estimatedPersonHours())
                : previous.estimatedEndAt();
        int extensionId = orders.addExtension(repairOrderId, employeeId, additionalPersonHours, conn);
        var estimate = orders.findEstimate(repairOrderId, conn);
        LocalDateTime newEnd = RepairSchedule.estimatedEnd(estimate.startsAt(), estimate.estimatedPersonHours());
        orders.updateEstimatedEnd(repairOrderId, newEnd, conn);
        if (newEnd.isAfter(previousEnd)) {
            new CancelRepairActivities(repairOrderId, facilityId, previousEnd, newEnd).execute(conn);
        }
        return extensionId;
    }
}
