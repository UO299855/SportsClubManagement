package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.factory.Factories;

import java.sql.Connection;
import java.util.List;

public class FindIncidentHistory {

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

    public List<IncidentHistoryDto> execute() {

        checkParams();

        try (Connection conn = new AppDatabase().getConnection()) {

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

        } catch (Exception e) {

            if (e instanceof RuntimeException runtime) {
                throw runtime;
            }

            throw new RuntimeException(e);
        }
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