package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import ips.clubmanagement.db.exception.PersistenceException;

public interface VoucherPurchaseGateway {

    record VoucherPurchaseDto(
            Integer id,
            Integer memberId,
            LocalDateTime purchasedAt,
            BigDecimal subtotal,
            BigDecimal quantityDiscountPct,
            BigDecimal memberDiscountPct,
            BigDecimal totalPaid
    ) {}

    int add(
            int memberId,
            BigDecimal subtotal,
            BigDecimal quantityDiscountPct,
            BigDecimal memberDiscountPct,
            BigDecimal totalPaid,
            Connection conn
    ) throws PersistenceException;

    Optional<VoucherPurchaseDto> findById(
            int purchaseId,
            Connection conn
    ) throws PersistenceException;

    /** Both start and end are included */
    List<VoucherPurchaseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn);

    /**
     * Both start and end are included
     * @return The ids (may be repeated) of voucher types purchased during the time interval
     */
    List<Integer> voucherTypesInTimeInterval(LocalDate start, LocalDate end, Connection conn);
}
