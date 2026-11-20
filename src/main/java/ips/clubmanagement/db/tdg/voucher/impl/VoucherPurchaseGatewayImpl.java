package ips.clubmanagement.db.tdg.voucher.impl;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class VoucherPurchaseGatewayImpl
        implements VoucherPurchaseGateway {

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/voucherPurchase.properties"
            );

    @Override
    public int addCompensationPurchase(int memberId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeInsert(
                QUERIES.getProperty("voucherPurchase.insertCompensation"),
                conn, memberId);
    }

    @Override
    public int add(
            int memberId,
            BigDecimal subtotal,
            BigDecimal quantityDiscountPct,
            BigDecimal memberDiscountPct,
            BigDecimal totalPaid,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeInsert(
                QUERIES.getProperty("voucherPurchase.insert"),
                conn,
                memberId,
                subtotal,
                quantityDiscountPct,
                memberDiscountPct,
                totalPaid
        );
    }

    @Override
    public Optional<VoucherPurchaseDto> findById(
            int purchaseId,
            Connection conn) throws PersistenceException {

        List<VoucherPurchaseDto> result =
                AppDatabase.executeQueryPojo(
                        VoucherPurchaseDto.class,
                        QUERIES.getProperty("voucherPurchase.findById"),
                        conn,
                        purchaseId
                );

        return result.stream().findFirst();
    }

    @Override
    public List<VoucherPurchaseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) {
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.atTime(23,59,59);
        String query = QUERIES.getProperty("voucherPurchase.findInTimeInterval");
        return AppDatabase.executeQueryPojo(
                VoucherPurchaseDto.class,
                query,
                conn,
                startTime,
                endTime
        );
    }

    @Override
    public List<Integer> voucherTypesInTimeInterval(LocalDate start, LocalDate end, Connection conn) {
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.atTime(23,59,59);
        String query = QUERIES.getProperty("voucherPurchase.voucherTypesInTimeInterval");
        return AppDatabase.executeQuerySingleColumn(query, conn, startTime, endTime);
    }
}
