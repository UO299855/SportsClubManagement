package ips.clubmanagement.db.tdg.voucher.impl;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class VoucherTypeGatewayImpl implements VoucherTypeGateway {

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/voucherType.properties"
            );

    @Override
    public Optional<VoucherTypeDto> findById(
            int voucherTypeId,
            Connection conn) throws PersistenceException {

        List<VoucherTypeDto> result =
                AppDatabase.executeQueryPojo(
                        VoucherTypeDto.class,
                        QUERIES.getProperty("voucherType.findById"),
                        conn,
                        voucherTypeId
                );

        return result.stream().findFirst();
    }

    @Override
    public List<VoucherTypeDto> findAll(
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                VoucherTypeDto.class,
                QUERIES.getProperty("voucherType.findAll"),
                conn
        );
    }
}
