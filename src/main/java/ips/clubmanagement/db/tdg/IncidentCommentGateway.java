package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;
import java.util.List;

public interface IncidentCommentGateway {

    void add(int incidentId, int authorId, String content, Connection conn) throws PersistenceException;

    List<Object[]> findIncidentId(int incidentId, Connection conn) throws PersistenceException;

}