package ips.clubmanagement.persistence.incidenthistory;

public interface IncidentHistoryGateway {

    void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue
    );
}