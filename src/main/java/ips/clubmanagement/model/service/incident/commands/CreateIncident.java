package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.FacilityGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;

import java.sql.Connection;

public class CreateIncident {

    private final int creatorId;
    private final int facilityId;
    private final IncidentType type;
    private final String description;

    public CreateIncident(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description) {

        this.creatorId = creatorId;
        this.facilityId = facilityId;
        this.type = type;
        this.description = description;
    }

    public int execute() {

        if (creatorId <= 0) {
            throw new IllegalArgumentException("Invalid creator id");
        }

        if (facilityId <= 0) {
            throw new IllegalArgumentException("Invalid facility id");
        }

        if (type == null) {
            throw new IllegalArgumentException("Incident type cannot be null");
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description cannot be empty");
        }

        EmployeeGateway employees =
                Factories.persistence.createEmployeeGateway();

        FacilityGateway facilities =
                Factories.persistence.createFacilityGateway();

        IncidentGateway incidents =
                Factories.persistence.createIncidentGateway();

        IncidentCommentGateway comments =
                Factories.persistence.createIncidentCommentGateway();

        IncidentHistoryGateway history =
                Factories.persistence.createIncidentHistoryGateway();

        try (Connection conn =
                     new AppDatabase().getConnection()) {

            conn.setAutoCommit(false);

            try {

                if (!employees.existsActive(
                        creatorId,
                        conn)) {

                    throw new IllegalArgumentException(
                            "Employee does not exist or is inactive"
                    );
                }

                if (!facilities.exists(
                        facilityId,
                        conn)) {

                    throw new IllegalArgumentException(
                            "Facility does not exist"
                    );
                }

                Integer existingId =
                        incidents.findExisting(
                                facilityId,
                                type,
                                conn
                        );

                if (existingId != null) {

                    comments.add(
                            existingId,
                            creatorId,
                            description,
                            conn
                    );

                    conn.commit();

                    return existingId;
                }

                int assignedId =
                        employees.findLeastBusyEmployee(
                                conn
                        );

                int incidentId =
                        incidents.add(
                                creatorId,
                                facilityId,
                                type,
                                description,
                                conn
                        );

                incidents.assign(
                        incidentId,
                        assignedId,
                        conn
                );

                history.add(
                        incidentId,
                        null,
                        IncidentChangeType.ASSIGNMENT.name(),
                        null,
                        String.valueOf(assignedId),
                        conn
                );

                history.add(
                        incidentId,
                        null,
                        IncidentChangeType.STATUS.name(),
                        IncidentStatus.OPEN.name(),
                        IncidentStatus.ASSIGNED.name(),
                        conn
                );

                conn.commit();

                return incidentId;

            } catch (Exception e) {

                conn.rollback();

                if (e instanceof RuntimeException runtime) {
                    throw runtime;
                }

                throw new RuntimeException(e);
            }

        } catch (Exception e) {

            if (e instanceof RuntimeException runtime) {
                throw runtime;
            }

            throw new RuntimeException(e);
        }
    }
}
