package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import java.sql.Connection;

public class CloseIncident {
    private final int incidentId;
    private final int employeeId;
    private final String resolution;

    // Obtenemos los gateways
    private final IncidentGateway incidents = Factories.persistence.createIncidentGateway();
    private final IncidentCommentGateway comments = Factories.persistence.createIncidentCommentGateway();
    private final IncidentHistoryGateway history = Factories.persistence.createIncidentHistoryGateway();

    public CloseIncident(int incidentId, int employeeId, String resolution) {
        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.resolution = resolution;
    }

    public void execute(){
        checkParams();
        // Open the con
        try (Connection conn = new AppDatabase().getConnection()){
            conn.setAutoCommit(false);

            // DB operations
            try {
                // Check status incident
                String status = incidents.findStatusIfAssignee(incidentId, employeeId, conn);
                if(status == null){
                    throw new IllegalArgumentException("Incident does not exist or "
                                        + "is not assigned to this employee");
                }

                // Only can close ASSIGNED INCIDENT
                if(!IncidentStatus.ASSIGNED.name().equals(status)){
                    throw new IllegalStateException("Only assigned incidents can be closed");
                }

                //Change the state
                int update = incidents.updateStatusIfAssigned(incidentId, employeeId, IncidentStatus.CLOSED.name(),
                                    conn);
                if(update != 1){
                    throw new IllegalStateException("Incident could not be closed "
                                                + "because its state or assignee changed");
                }

                // Save the resolution comment
                comments.add(incidentId, employeeId, resolution.trim(), conn);

                // Save the historial change
                history.add(incidentId, employeeId, IncidentChangeType.STATUS.name(),
                            IncidentStatus.ASSIGNED.name(), IncidentStatus.CLOSED.name(), conn);

                // Confirm the operation
                conn.commit();
            } catch (Exception e){
                conn.rollback();
                if(e instanceof RuntimeException runtime){
                    throw runtime;
                }
                throw new RuntimeException(e);
            }
        } catch (Exception e){
            if(e instanceof RuntimeException runtime){
                throw runtime;
            }
            throw new RuntimeException(e);
        }
    }

    private void checkParams(){
        if(incidentId <= 0){
            throw new IllegalArgumentException("Invalid incident id");
        }

        if(employeeId <= 0){
            throw new IllegalArgumentException("Invalid employee id");
        }

        if(resolution == null || resolution.isBlank()){
            throw new IllegalArgumentException("Resolution cannot be empty");
        }
    }
}
