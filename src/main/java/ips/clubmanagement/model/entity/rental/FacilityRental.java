package ips.clubmanagement.model.entity.rental;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Alquiler de una instalación completa durante un día natural a un tercero.
 */
public record FacilityRental(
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
        RentalStatus status,
        DepositStatus depositStatus,
        InspectionResult inspectionResult,
        Integer inspectedByEmployeeId,
        LocalDateTime closedAt,
        LocalDateTime cancelledAt,
        RentalCancellationReason cancellationReason,
        Integer cancellationReferenceId,
        LocalDateTime refundRequestedAt,
        LocalDateTime refundApprovedAt
) {
}
