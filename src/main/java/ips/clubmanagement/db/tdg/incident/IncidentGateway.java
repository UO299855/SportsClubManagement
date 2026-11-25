package ips.clubmanagement.db.tdg.incident;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.entity.incident.IncidentType;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface IncidentGateway {

    record IncidentDto(Integer id, String facilityName, String type, String status, String description, Timestamp createdAt, String employeeName) {}
    record IncidentRecord(Integer id,
                          Integer facilityId,
                          Integer creatorId,
                          Integer assigneeId,
                          String type,
                          String status,
                          String description,
                          Timestamp createdAt
                          ) {}

    record IncidentSnapshotDto(
            Integer id,
            Integer facilityId,
            String facilityName,
            String type,
            String status, // Estado reconstruido en la fecha 'end'
            Timestamp createdAt
    ) {}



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

    void addReporter(int incidentId, int employeeId, Connection conn) throws PersistenceException;

    List<IncidentRecord> findAll(Connection conn) throws PersistenceException;
    List<IncidentRecord> findDuring(LocalDate start, LocalDate end, Connection conn) throws PersistenceException;


    void assign(
            int incidentId,
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    List<IncidentSnapshotDto> findSnapshotsInTimeInterval(
            LocalDate start,
            LocalDate end,
            Connection conn
    ) throws PersistenceException;

    void setAssigned(
            int incidentId,
            Connection conn
    ) throws PersistenceException;

    List<IncidentDto> findByCreator(
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    String findStatusIfCreator(
            int incidentId,
            int employeeId,
            Connection conn
    ) throws PersistenceException;

    List<IncidentDto> findByAssignee(int employeeId, Connection conn) throws PersistenceException;
    String findStatusIfAssignee(int incidentId, int employeeId, Connection conn)
            throws PersistenceException;
    String lockStatusIfAssignee(int incidentId, int employeeId, Connection conn)
            throws PersistenceException;
    int updateStatusIfAssigned(int incidenId, int employeeId, String newStatus, Connection conn)
            throws PersistenceException;

    Optional<IncidentRecord> findById(int incidentId, Connection conn) throws PersistenceException;


    record AdminIncidentDto(
            Integer id,
            String facilityName,
            String type,
            String status,
            String description,
            Timestamp createdAt,
            Integer creatorId,
            String creatorName,
            Integer assigneeId,
            String assigneeName,
            Integer teamId
    ) {}

    List<AdminIncidentDto> findForAdmin(
            LocalDate date,
            IncidentType type,
            Integer creatorId,
            Integer assigneeId,
            Connection conn
    ) throws PersistenceException;

    Optional<AdminIncidentDto> findDetailsForAdmin(
            int incidentId,
            Connection conn
    ) throws PersistenceException;


    int reassign(
            int incidentId,
            Integer newEmployeeId,
            String newStatus,
            String previousStatus,
            Connection conn
    ) throws PersistenceException;




}
