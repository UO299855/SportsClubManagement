package ips.clubmanagement.db.tdg.voucher.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.voucher.VoucherUseGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Properties;

public class VoucherUseGatewayImpl implements VoucherUseGateway {
    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/voucherUse.properties"
            );

    @Override
    public List<VoucherUseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) {
        String query = QUERIES.getProperty("voucherUse.findInTimeInterval");
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23, 59, 59);
        return AppDatabase.executeQueryPojo(VoucherUseDto.class, query, conn, startTime, endTime);
    }

    @Override
    public List<VoucherUseDto> findDuring(LocalDate start, LocalDate end, Connection conn) {

        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);

        String query = QUERIES.getProperty("voucherUse.findDuring");
        return AppDatabase.executeQueryPojo(
                VoucherUseDto.class,
                query,
                conn,
                startTime,
                endTime);
    }
}
