package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Collection;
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

    List<VoucherDto> findByPurchaseIds(
            Collection<Integer> puchaseIds,
            Connection conn
    ) throws PersistenceException;
}
