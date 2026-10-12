package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;

import java.sql.Connection;

public class AddComment {

    private final int incidentId;
    private final int employeeId;
    private final String comment;

    public AddComment(
            int incidentId,
            int employeeId,
            String comment) {

        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.comment = comment;
    }

    public void execute() {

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

        if (comment == null || comment.isBlank()) {
            throw new IllegalArgumentException(
                    "Comment cannot be empty"
            );
        }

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

                String status =
                        incidents.findStatusIfCreator(
                                incidentId,
                                employeeId,
                                conn
                        );

                if (status == null) {
                    throw new IllegalArgumentException(
                            "Incident does not exist or was not created by this employee"
                    );
                }

                comments.add(
                        incidentId,
                        employeeId,
                        comment,
                        conn
                );

                if (IncidentStatus.PENDING_REPLY
                        .name()
                        .equals(status)) {

                    incidents.setAssigned(
                            incidentId,
                            conn
                    );

                    history.add(
                            incidentId,
                            employeeId,
                            IncidentChangeType.STATUS.name(),
                            IncidentStatus.PENDING_REPLY.name(),
                            IncidentStatus.ASSIGNED.name(),
                            conn
                    );
                }

                conn.commit();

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
