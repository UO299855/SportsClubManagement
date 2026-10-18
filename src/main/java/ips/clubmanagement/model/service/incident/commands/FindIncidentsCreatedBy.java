package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentGateway.IncidentDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindIncidentsCreatedBy implements Command<List<IncidentDto>> {

    private final int employeeId;

    // Gateways
    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    public FindIncidentsCreatedBy(int employeeId) {
        this.employeeId = employeeId;
    }

    @Override
    public List<IncidentDto> execute(Connection conn) throws PersistenceException {
        checkParams();

        if (!employees.existsActive(employeeId, conn)) {

            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive"
            );
        }

        return incidents.findByCreator(employeeId, conn);
    }

    private void checkParams(){
        if (employeeId <= 0) {
            throw new IllegalArgumentException("Invalid employee id");
        }
    }
}
