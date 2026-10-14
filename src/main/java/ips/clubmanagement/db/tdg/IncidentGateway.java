package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.model.entity.IncidentType;

import java.sql.Connection;
import java.util.List;

public interface IncidentGateway {

    Integer findExisting(
            int facilityId,
            IncidentType type,
            Connection conn
    ) throws PersistenceException;

    int add(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description,
            Connection conn
    ) throws PersistenceException;

    void assign(
            int incidentId,
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    void setAssigned(
            int incidentId,
            Connection conn
    ) throws PersistenceException;

    List<Object[]> findByCreator(
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    String findStatusIfCreator(
            int incidentId,
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    List<Object[]> findByAssignee(int employeeId, Connection conn) throws PersistenceException;
    String findStatusIfAssignee(int incidentId, int employeeId, Connection conn)
            throws PersistenceException;
    int updateStatusIfAssigned(int incidenId, int employeeId, String newStatus, Connection conn)
            throws PersistenceException;
}