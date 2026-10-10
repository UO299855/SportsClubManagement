package ips.clubmanagement.persistence;

import ips.clubmanagement.persistence.employee.EmployeeGateway;
import ips.clubmanagement.persistence.facility.FacilityGateway;
import ips.clubmanagement.persistence.incident.IncidentGateway;
import ips.clubmanagement.persistence.incidentcomment.IncidentCommentGateway;
import ips.clubmanagement.persistence.incidenthistory.IncidentHistoryGateway;

public interface PersistenceFactory {

    EmployeeGateway forEmployee();

    FacilityGateway forFacility();

    IncidentGateway forIncident();

    IncidentCommentGateway forIncidentComment();

    IncidentHistoryGateway forIncidentHistory();
}
