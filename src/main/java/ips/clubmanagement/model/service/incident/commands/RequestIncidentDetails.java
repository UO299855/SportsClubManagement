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

public class RequestIncidentDetails implements Command<Void> {
    private final int incidentId;
    private final int employeeId;
    private final String message;

    // Obtenemos los gateways
    private final IncidentGateway incidents = Factories.persistence.createIncidentGateway();
    private final IncidentCommentGateway comments = Factories.persistence.createIncidentCommentGateway();
    private final IncidentHistoryGateway history = Factories.persistence.createIncidentHistoryGateway();

    public RequestIncidentDetails(int incidentId, int employeeId, String message) {
        this.incidentId = incidentId;
        this.employeeId = employeeId;
        this.message = message;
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

        // Only ASSIGNED incidents can request details
        if(!IncidentStatus.ASSIGNED.name().equals(status)){
            throw new IllegalStateException("Only assigned incidents can request details");
        }

        //Change the status from ASSIGNED to PENDING_REPLY
        int update = incidents.updateStatusIfAssigned(incidentId, employeeId, IncidentStatus.PENDING_REPLY.name(),
                conn);
        if(update != 1){
            throw new IllegalStateException("Incident could not request details "
                    + "because its state or assignee changed");
        }

        // Save the details request comment
        comments.add(incidentId, employeeId, message.trim(), conn);

        // Save the historial change
        history.add(incidentId, employeeId, IncidentChangeType.STATUS.name(),
                IncidentStatus.ASSIGNED.name(), IncidentStatus.PENDING_REPLY.name(), conn);

        return null;
    }

    private void checkParams(){
        if(incidentId <= 0){
            throw new IllegalArgumentException("Invalid incident id");
        }

        if(employeeId <= 0){
            throw new IllegalArgumentException("Invalid employee id");
        }

        if(message == null || message.isBlank()){
            throw new IllegalArgumentException("Details cannot be empty");
        }
    }
}
