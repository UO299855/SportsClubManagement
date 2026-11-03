package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Timestamp;
import java.util.Optional;

import ips.clubmanagement.db.exception.PersistenceException;

public interface VoucherPurchaseGateway {

    record VoucherPurchaseDto(
            Integer id,
            Integer memberId,
            Timestamp purchasedAt,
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
}
