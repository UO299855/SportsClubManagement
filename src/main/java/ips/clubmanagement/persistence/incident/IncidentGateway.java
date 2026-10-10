package ips.clubmanagement.persistence.incident;

import ips.clubmanagement.model.entity.IncidentType;

import java.util.List;

public interface IncidentGateway {
    Integer findExisting(
            int facilityId,
            IncidentType type
    );

    int add(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description
    );

    void assign(
            int incidentId,
            int employeeId
    );

    void setAssigned(int incidentId);

    List<Object[]> findByCreator(int employeeId);

    String findStatusIfCreator(
            int incidentId,
            int employeeId
    );
}
