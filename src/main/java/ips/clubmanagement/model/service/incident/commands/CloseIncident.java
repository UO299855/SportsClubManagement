package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.IncidentGateway;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.IncidentChangeType;
import ips.clubmanagement.model.entity.IncidentStatus;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;

public class CloseIncident implements Command<Void> {
    private final int incidentId;
    private final int employeeId;
    private final String resolution;

    // Gateways
    private final IncidentGateway incidents = Factories.persistence.createIncidentGateway();
    private final IncidentCommentGateway comments = Factories.persistence.createIncidentCommentGateway();
    private final IncidentHistoryGateway history = Factories.persistence.createIncidentHistoryGateway();

    public CloseIncident(int incidentId, int employeeId, String resolution) {
        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.resolution = resolution;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        checkParams();
        // DB operations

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

        return null;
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
