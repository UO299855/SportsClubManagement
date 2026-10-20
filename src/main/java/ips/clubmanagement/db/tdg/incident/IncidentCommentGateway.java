package ips.clubmanagement.db.tdg.incident;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.List;

public interface IncidentCommentGateway {

    // Importante
    record IncidentCommentDto(Integer id, Integer authorId, String authorName, String content, Timestamp createdAt) {}

    void add(int incidentId, int authorId, String content, Connection conn) throws PersistenceException;

    List<IncidentCommentDto> findIncidentId(int incidentId, Connection conn) throws PersistenceException;

}