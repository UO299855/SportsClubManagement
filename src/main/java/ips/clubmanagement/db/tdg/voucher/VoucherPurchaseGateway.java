package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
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

    int addCompensationPurchase(int memberId, Connection conn)
            throws PersistenceException;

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

    List<VoucherPurchaseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn);

    List<Integer> voucherTypesInTimeInterval(LocalDate start, LocalDate end, Connection conn);
}
