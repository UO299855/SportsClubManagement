package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;

public class ResolveDueRepairOrders implements Command<Integer> {
    @Override
    public Integer execute(Connection conn) {
        var orders = Factories.persistence.createRepairOrderGateway();
        int closed = 0;
        for (var order : orders.findDue(conn)) {
            if (!Factories.persistence.createCourseGateway().lockFacility(order.facilityId(), conn)) {
                throw new IllegalStateException("La instalación de la incidencia no existe.");
            }
            String status = orders.lockStatus(order.id(), conn);
            if (!"OPEN".equals(status)) {
                continue;
            }
            var estimate = orders.findEstimate(order.id(), conn);
            if (estimate.estimatedEndAt() == null) {
                orders.updateEstimatedEnd(order.id(),
                        RepairSchedule.estimatedEnd(estimate.startsAt(), estimate.estimatedPersonHours()), conn);
            }
            int updated = orders.closeIfDue(order.id(), conn);
            if (updated == 1 && !order.facilityId().equals(orders.findFacilityId(order.id(), conn))) {
                throw new IllegalStateException("La instalación de la incidencia ha cambiado.");
            }
            closed += updated;
        }
        return closed;
    }
}
