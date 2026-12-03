package ips.clubmanagement.model.entity.rental;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RentalRefund(int id, int rentalId, String externalCustomerName, String facilityName,
                           BigDecimal usageAmount, BigDecimal depositAmount, LocalDateTime requestedAt,
                           RentalCancellationReason cancellationReason, Integer cancellationReferenceId) {
}
