package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindIncidentsForAdmin implements Command<List<AdminIncidentDto>> {

    private final int adminId;
    private final LocalDate date;
    private final IncidentType type;
    private final Integer creatorId;
    private final Integer assigneeId;

    // Gateways
    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    public FindIncidentsForAdmin(
            int adminId,
            LocalDate date,
            IncidentType type,
            Integer creatorId,
            Integer assigneeId) {

        this.adminId = adminId;
        this.date = date;
        this.type = type;
        this.creatorId = creatorId;
        this.assigneeId = assigneeId;
    }


    @Override
    public List<AdminIncidentDto> execute(Connection conn) throws PersistenceException, BusinessException {
        return List.of();
    }
}
