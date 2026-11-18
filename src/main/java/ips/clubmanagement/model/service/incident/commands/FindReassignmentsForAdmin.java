package ips.clubmanagement.model.service.incident.commands;

import java.sql.Connection;
import java.util.Comparator;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentChangeType;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.command.Command;

public class FindReassignmentsForAdmin
        implements Command<List<IncidentHistoryDto>> {

    private final int adminId;
    private final int incidentId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    public FindReassignmentsForAdmin(
            int adminId,
            int incidentId) {

        this.adminId = adminId;
        this.incidentId = incidentId;
    }

    @Override
    public List<IncidentHistoryDto> execute(Connection conn)
            throws PersistenceException {

        checkParams();

        // Comprobar que es un administrador activo
        var admin = employees.findById(adminId, conn)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Administrator does not exist"));

        if (!Boolean.TRUE.equals(admin.isActive())
                || !Role.ADMIN.name().equals(admin.role())) {

            throw new IllegalArgumentException(
                    "Employee is not an active administrator");
        }

        // Comprobar que existe la incidencia
        if (incidents.findById(incidentId, conn).isEmpty()) {
            throw new IllegalArgumentException(
                    "Incident does not exist");
        }

        // Recuperar el historial existente
        List<IncidentHistoryDto> changes =
                history.findByIncidentId(incidentId, conn);

        // Filtrar únicamente las reasignaciones
        // y ordenarlas de más reciente a más antigua
        return changes.stream()
                .filter(h ->
                        IncidentChangeType.REASSIGNMENT
                                .name().equals(h.changeType()))
                .sorted(Comparator
                        .comparing(IncidentHistoryDto::createdAt)
                        .thenComparing(IncidentHistoryDto::id)
                        .reversed())
                .toList();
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
