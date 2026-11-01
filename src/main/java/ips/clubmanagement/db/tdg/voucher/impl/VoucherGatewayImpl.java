package ips.clubmanagement.db.tdg.voucher.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class VoucherGatewayImpl implements VoucherGateway {

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/voucher.properties"
            );

    @Override
    public int add(
            int purchaseId,
            int voucherTypeId,
            BigDecimal unitPrice,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeInsert(
                QUERIES.getProperty("voucher.insert"),
                conn,
                purchaseId,
                voucherTypeId,
                unitPrice
        );
    }

    @Override
    public List<VoucherDto> findByPurchaseId(
            int purchaseId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                VoucherDto.class,
                QUERIES.getProperty("voucher.findByPurchaseId"),
                conn,
                purchaseId
        );
    }
}
