package ips.clubmanagement.db.tdg.rental;

import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FacilityRentalGateway {

    record RentalDto(
            Integer id,
            Integer facilityId,
            String facilityName,
            Integer externalCustomerId,
            String externalCustomerName,
            Integer createdByEmployeeId,
            LocalDateTime start,
            LocalDateTime end,
            BigDecimal usagePrice,
            BigDecimal compensationAmount,
            BigDecimal singleUsePrice,
            BigDecimal depositAmount,
            String status,
            String depositStatus,
            String inspectionResult,
            Integer inspectedByEmployeeId,
            LocalDateTime closedAt,
            LocalDateTime cancelledAt,
            String cancellationReason,
            Integer cancellationReferenceId,
            LocalDateTime refundRequestedAt,
            LocalDateTime refundApprovedAt
    ) {
    }

    record CountDto(Long total) {
    }

    record IdDto(Integer id) {
    }

    record RefundDto(Integer id, Integer rentalId, String externalCustomerName, String facilityName,
                     BigDecimal usageAmount, BigDecimal depositAmount, LocalDateTime requestedAt,
                     String cancellationReason, Integer cancellationReferenceId) {
    }

    int add(RentalDto rental, Connection conn) throws PersistenceException;

    Optional<RentalDto> findById(int id, Connection conn) throws PersistenceException;

    List<RentalDto> find(Integer facilityId, LocalDate date, String status, Connection conn)
            throws PersistenceException;

    List<RentalDto> findOverlappingActive(int facilityId, LocalDateTime from, LocalDateTime to, Connection conn)
            throws PersistenceException;

    boolean hasActiveOverlap(int facilityId, LocalDateTime from, LocalDateTime to, Connection conn)
            throws PersistenceException;

    boolean lockFacility(int facilityId, Connection conn) throws PersistenceException;

    boolean lockById(int rentalId, Connection conn) throws PersistenceException;

    int markDueForInspection(LocalDateTime now, Connection conn) throws PersistenceException;

    int completeInspection(int rentalId, String inspectionResult, String depositStatus, int employeeId,
                           LocalDateTime closedAt, Connection conn) throws PersistenceException;

    int cancel(int rentalId, String reason, int referenceId, LocalDateTime cancelledAt, Connection conn)
            throws PersistenceException;

    void addRefund(int rentalId, BigDecimal usageAmount, BigDecimal depositAmount, Connection conn);

    List<RefundDto> findPendingRefunds(Connection conn);

    Optional<RefundDto> findPendingRefund(int rentalId, Connection conn);

    int approveRefund(int rentalId, int employeeId, LocalDateTime approvedAt, Connection conn);
}
