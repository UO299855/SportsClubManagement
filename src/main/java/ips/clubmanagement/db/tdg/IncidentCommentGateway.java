package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;

public interface IncidentCommentGateway {

    void add(
            int incidentId,
            int authorId,
            String content,
            Connection conn
    ) throws PersistenceException;
}