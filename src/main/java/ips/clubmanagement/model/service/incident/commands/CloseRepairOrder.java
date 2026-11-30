package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;

public record CloseRepairOrder(int repairOrderId, int employeeId) implements Command<Void> {
    @Override
    public Void execute(Connection conn) {
        if (repairOrderId <= 0 || employeeId <= 0) {
            throw new IllegalArgumentException("La orden y el empleado deben tener identificadores válidos.");
        }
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
        if (orders.closeByEmployee(repairOrderId, employeeId, conn) != 1) {
            throw new IllegalStateException("La orden está cerrada o el empleado no existe.");
        }
        if (!facilityId.equals(orders.findFacilityId(repairOrderId, conn))
                || !incidentId.equals(orders.findIncidentId(repairOrderId, conn))) {
            throw new IllegalStateException("La instalación de la incidencia ha cambiado.");
        }
        return null;
    }
}
