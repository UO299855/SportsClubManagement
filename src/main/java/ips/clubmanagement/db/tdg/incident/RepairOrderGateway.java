package ips.clubmanagement.db.tdg.incident;

import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;

public interface RepairOrderGateway {
    record FacilityRepairDto(LocalDateTime startsAt, LocalDateTime estimatedEndAt) {}

    record OpenOrderDto(Integer id, BigDecimal estimatedPersonHours, LocalDateTime startsAt, LocalDateTime estimatedEndAt) {
        public OpenOrderDto(Integer id, BigDecimal estimatedPersonHours) {
            this(id, estimatedPersonHours, null, null);
        }
    }
    record EstimateDto(LocalDateTime startsAt, LocalDateTime estimatedEndAt, BigDecimal estimatedPersonHours) {}
    record DueOrderDto(Integer id, Integer facilityId) {}

    int add(int incidentId, int employeeId, LocalDateTime startsAt, LocalDateTime estimatedEndAt,
            BigDecimal estimatedPersonHours, Connection conn)
            throws PersistenceException;

    boolean hasActiveForFacility(int facilityId, Connection conn) throws PersistenceException;

    boolean hasOverlappingForFacility(int facilityId, LocalDateTime start, LocalDateTime end, Connection conn)
            throws PersistenceException;

    List<FacilityRepairDto> findOpenForFacilityOn(int facilityId, LocalDate date, Connection conn)
            throws PersistenceException;

    Integer findFacilityId(int repairOrderId, Connection conn) throws PersistenceException;
    Integer findIncidentId(int repairOrderId, Connection conn) throws PersistenceException;

    List<OpenOrderDto> findOpenByIncident(int incidentId, Connection conn) throws PersistenceException;

    String lockStatus(int repairOrderId, Connection conn) throws PersistenceException;

    int addExtension(int repairOrderId, int employeeId, BigDecimal additionalPersonHours, Connection conn)
            throws PersistenceException;

    EstimateDto findEstimate(int repairOrderId, Connection conn) throws PersistenceException;
    void updateEstimatedEnd(int repairOrderId, LocalDateTime estimatedEndAt, Connection conn) throws PersistenceException;

    int closeByEmployee(int repairOrderId, int employeeId, Connection conn) throws PersistenceException;
    List<DueOrderDto> findDue(Connection conn) throws PersistenceException;
    int closeIfDue(int repairOrderId, Connection conn) throws PersistenceException;
}
