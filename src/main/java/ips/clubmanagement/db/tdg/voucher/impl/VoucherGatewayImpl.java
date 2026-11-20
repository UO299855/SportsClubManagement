package ips.clubmanagement.db.tdg.voucher.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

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
    public List<VoucherDto> findByPurchaseId(int purchaseId, Connection conn) throws PersistenceException {
        return findByPurchaseIds(List.of(purchaseId), conn);
    }

    @Override
    public List<VoucherDto> findByPurchaseIds(
            Collection<Integer> ids,
            Connection conn) throws PersistenceException {

        if(ids.isEmpty()) return List.of();
        String query = PropertiesUtil.fillPlaceholders(QUERIES, "voucher.findByPurchaseIds", ids);
        return AppDatabase.executeQueryPojo(VoucherDto.class, query, conn, ids.toArray());
    }

    @Override
    public Optional<VoucherDto> findById(int voucherId, Connection conn) {
        String query = QUERIES.getProperty("voucher.findById");
        return AppDatabase.executeQueryPojo(VoucherDto.class, query, conn, voucherId).stream().findFirst();
    }

    @Override
    public List<VoucherDto> findByMemberId(
            int memberId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                VoucherDto.class,
                QUERIES.getProperty("voucher.findByMemberId"),
                conn,
                memberId
        );
    }

    @Override
    public List<VoucherBalanceDto> findBalancesByMemberId(
            int memberId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                VoucherBalanceDto.class,
                QUERIES.getProperty("voucher.findBalancesByMemberId"),
                conn,
                memberId
        );
    }

    @Override
    public long countUsesByVoucherId(
            int voucherId,
            Connection conn) throws PersistenceException {

        List<VoucherUseCountDto> result =
                AppDatabase.executeQueryPojo(
                        VoucherUseCountDto.class,
                        QUERIES.getProperty("voucher.countUsesByVoucherId"),
                        conn,
                        voucherId
                );

        return result.get(0).usedUses();
    }

    @Override
    public long countCompensationUsesByVoucherId(
            int voucherId,
            Connection conn) throws PersistenceException {

        List<VoucherCompensationCountDto> result = AppDatabase.executeQueryPojo(
                VoucherCompensationCountDto.class,
                QUERIES.getProperty("voucher.countCompensationUsesByVoucherId"),
                conn,
                voucherId
        );
        return result.get(0).bonusUses();
    }

    @Override
    public int addUse(
            int voucherId,
            int facilityId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeUpdate(
                QUERIES.getProperty("voucher.insertUse"),
                conn,
                voucherId,
                facilityId
        );
    }

    @Override
    public Optional<ReservationVoucherDto> findReservationVoucher(
            int reservationId, int memberId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(
                ReservationVoucherDto.class,
                QUERIES.getProperty("voucher.findReservationVoucher"),
                conn, reservationId, memberId).stream().findFirst();
    }

    @Override
    public int addCompensation(int cancellationId, int voucherId,
                               Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("voucher.insertCompensation"),
                conn, cancellationId, voucherId);
    }

    @Override
    public int refundReservationUse(int reservationId, int memberId,
                                    Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("voucher.refundReservationUse"),
                conn, reservationId, memberId
        );
    }

    @Override
    public int addReservationUse(
            int voucherId,
            int facilityId,
            int reservationId,
            int memberId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeUpdate(
                QUERIES.getProperty("voucher.insertReservationUse"),
                conn,
                voucherId,
                facilityId,
                reservationId,
                memberId
        );
    }
}