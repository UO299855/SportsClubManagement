package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindIncidentHistory implements Command<List<IncidentHistoryDto>> {

    private final int incidentId;
    private final int employeeId;

    // Gateways
    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final IncidentGateway incidents =
            Factories.persistence.createIncidentGateway();

    private final IncidentHistoryGateway history =
            Factories.persistence.createIncidentHistoryGateway();

    public FindIncidentHistory(
            int incidentId,
            int employeeId) {

        this.incidentId = incidentId;
        this.employeeId = employeeId;
    }

    @Override
    public List<IncidentHistoryDto> execute(Connection conn) throws PersistenceException {

        checkParams();

        // Check that the employee exists and is active
        if (!employees.existsActive(employeeId, conn)) {
            throw new IllegalArgumentException("Employee does not exist or is inactive");
        }

        // Check whether the employee created the incident
        String statusIfCreator =
                incidents.findStatusIfCreator(incidentId, employeeId, conn);

        // Check whether the incident is assigned to the employee
        String statusIfAssignee =
                incidents.findStatusIfAssignee(incidentId, employeeId, conn);

        // Only the creator or assignee can consult the history
        if (statusIfCreator == null && statusIfAssignee == null) {

            throw new IllegalArgumentException("Employee cannot access this incident history");
        }

        // Retrieve incident history
        return history.findByIncidentId(incidentId, conn);
    }

    private void checkParams() {

        if (incidentId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid incident id"
            );
        }

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id"
            );
        }
    }
}
