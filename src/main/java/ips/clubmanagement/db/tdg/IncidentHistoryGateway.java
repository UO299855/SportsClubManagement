package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;

public interface IncidentHistoryGateway {

    void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue,
            Connection conn
    ) throws PersistenceException;
}