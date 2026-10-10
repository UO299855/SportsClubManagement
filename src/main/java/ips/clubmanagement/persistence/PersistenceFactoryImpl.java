package ips.clubmanagement.persistence;

import ips.clubmanagement.persistence.employee.EmployeeGateway;
import ips.clubmanagement.persistence.employee.impl.EmployeeGatewayImpl;
import ips.clubmanagement.persistence.facility.FacilityGateway;
import ips.clubmanagement.persistence.facility.impl.FacilityGatewayImpl;
import ips.clubmanagement.persistence.incident.IncidentGateway;
import ips.clubmanagement.persistence.incident.impl.IncidentGatewayImpl;
import ips.clubmanagement.persistence.incidentcomment.IncidentCommentGateway;
import ips.clubmanagement.persistence.incidentcomment.impl.IncidentCommentGatewayImpl;
import ips.clubmanagement.persistence.incidenthistory.IncidentHistoryGateway;
import ips.clubmanagement.persistence.incidenthistory.impl.IncidentHistoryGatewayImpl;

public class PersistenceFactoryImpl
        implements PersistenceFactory {

    @Override
    public EmployeeGateway forEmployee() {
        return new EmployeeGatewayImpl();
    }

    @Override
    public FacilityGateway forFacility() {
        return new FacilityGatewayImpl();
    }

    @Override
    public IncidentGateway forIncident() {
        return new IncidentGatewayImpl();
    }

    @Override
    public IncidentCommentGateway forIncidentComment() {
        return new IncidentCommentGatewayImpl();
    }

    @Override
    public IncidentHistoryGateway forIncidentHistory() {
        return new IncidentHistoryGatewayImpl();
    }
}
