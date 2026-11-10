package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;

public interface VoucherGateway {

    record VoucherDto(
            Integer id,
            Integer purchaseId,
            Integer voucherTypeId,
            BigDecimal unitPrice
    ) {}

    record VoucherUseCountDto(Long usedUses) {}

    record VoucherBalanceDto(
            Integer id,
            Integer purchaseId,
            String typeName,
            String facilityType,
            Integer includedUses,
            Long usedUses,
            BigDecimal unitPrice
    ) {
        public long remainingUses() {
            return Math.max(0, includedUses.longValue() - usedUses);
        }
    }

    int add(
            int purchaseId,
            int voucherTypeId,
            BigDecimal unitPrice,
            Connection conn
    ) throws PersistenceException;

    List<VoucherDto> findByPurchaseId(
            int purchaseId,
            Connection conn
    ) throws PersistenceException;

    List<VoucherDto> findByMemberId(
            int memberId,
            Connection conn
    ) throws PersistenceException;

    List<VoucherBalanceDto> findBalancesByMemberId(
            int memberId,
            Connection conn
    ) throws PersistenceException;

    long countUsesByVoucherId(
            int voucherId,
            Connection conn
    ) throws PersistenceException;

    int addUse(
            int voucherId,
            int facilityId,
            Connection conn
    ) throws PersistenceException;
}
