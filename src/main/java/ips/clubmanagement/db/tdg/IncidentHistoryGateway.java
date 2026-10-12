package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;
import java.util.List;

public interface IncidentHistoryGateway {

    void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue,
            Connection conn
    ) throws PersistenceException;

    // Recuperamos todos los cambios asignados a una incidencia
    List<Object[]> findByIncidentId(int incidentId, Connection conn) throws PersistenceException;
}