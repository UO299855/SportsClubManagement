package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.IncidentGateway.IncidentDto;
import ips.clubmanagement.factory.Factories;

import java.sql.Connection;
import java.util.List;

public class FindIncidentsCreatedBy {

    private final int employeeId;

    public FindIncidentsCreatedBy(int employeeId) {
        this.employeeId = employeeId;
    }

    public List<IncidentDto> execute() {

        try (Connection conn =
                     new AppDatabase().getConnection()) {

            if (!Factories.persistence
                    .createEmployeeGateway()
                    .existsActive(employeeId, conn)) {

                throw new IllegalArgumentException(
                        "Employee does not exist or is inactive"
                );
            }

            return Factories.persistence
                    .createIncidentGateway()
                    .findByCreator(employeeId, conn);

        } catch (Exception e) {

            if (e instanceof RuntimeException runtime) {
                throw runtime;
            }

            throw new RuntimeException(e);
        }
    }
}