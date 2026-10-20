package ips.clubmanagement.db.tdg.incident;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.List;

public interface IncidentHistoryGateway {

    record IncidentHistoryDto(Integer id, String changeType, String previousValue, String newValue, Integer authorId, String authorName, Timestamp createdAt) {}

    void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue,
            Connection conn
    ) throws PersistenceException;

    // Recuperamos todos los cambios asignados a una incidencia
    List<IncidentHistoryDto> findByIncidentId(int incidentId, Connection conn) throws PersistenceException;
}