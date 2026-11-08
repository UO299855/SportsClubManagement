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


    record VoucherUseCountDto(Long usedUses) {}

    long countUsesByVoucherId(
            int voucherId,
            Connection conn
    ) throws PersistenceException;

}
