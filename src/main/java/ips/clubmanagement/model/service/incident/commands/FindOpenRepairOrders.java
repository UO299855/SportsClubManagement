package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.tdg.incident.RepairOrderGateway.OpenOrderDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public record FindOpenRepairOrders(int incidentId, int employeeId) implements Command<List<OpenOrderDto>> {
    @Override
    public List<OpenOrderDto> execute(Connection conn) {
        if (incidentId <= 0 || employeeId <= 0) {
            throw new IllegalArgumentException("La incidencia y el empleado deben tener identificadores válidos.");
        }
        String status = Factories.persistence.createIncidentGateway().findStatusIfAssignee(incidentId, employeeId, conn);
        if (status == null) {
            throw new IllegalArgumentException("La incidencia no existe o no está asignada a este empleado.");
        }
        return Factories.persistence.createRepairOrderGateway().findOpenByIncident(incidentId, conn);
    }
}
