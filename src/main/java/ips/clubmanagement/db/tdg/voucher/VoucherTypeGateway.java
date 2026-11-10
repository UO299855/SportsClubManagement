package ips.clubmanagement.db.tdg.voucher;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import ips.clubmanagement.db.exception.PersistenceException;

public interface VoucherTypeGateway {

    record VoucherTypeDto(
            Integer id,
            String name,
            String facilityType,
            BigDecimal price,
            Integer includedUses
    ) {}

    Optional<VoucherTypeDto> findById(
            int voucherTypeId,
            Connection conn
    ) throws PersistenceException;

    List<VoucherTypeDto> findByIds(Collection<Integer> ids, Connection conn) throws PersistenceException;

    List<VoucherTypeDto> findAll(
            Connection conn
    ) throws PersistenceException;
}
