package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.command.Command;

public class FindIncidentDetailsForAdmin
        implements Command<AdminIncidentDto> {

    private final int adminId;
    private final int incidentId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    public FindIncidentDetailsForAdmin(
            int adminId, int incidentId) {
        this.adminId = adminId;
        this.incidentId = incidentId;
    }

    @Override
    public AdminIncidentDto execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // Comprobar que el administrador existe y está activo
        var admin = employees.findById(adminId, conn);

        if (admin.isEmpty()) {
            throw new IllegalArgumentException(
                    "Administrator does not exist or is inactive");
        }

        // Comprobar que tiene el rol de administrador
        if (!Role.ADMIN.name().equals(admin.get().role())) {
            throw new IllegalArgumentException(
                    "Employee is not an administrator");
        }

        // Recuperar la incidencia seleccionada
        return incidents.findDetailsForAdmin(incidentId, conn)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Incident does not exist"));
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
    }
}
