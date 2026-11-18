package ips.clubmanagement.db.tdg.voucher;

import ips.clubmanagement.db.exception.PersistenceException;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface VoucherGateway {

    record VoucherDto(
            Integer id,
            Integer purchaseId,
            Integer voucherTypeId,
            BigDecimal unitPrice
    ) {}

    record VoucherUseCountDto(Long usedUses) {}
    record VoucherCompensationCountDto(Long bonusUses) {}

    record ReservationVoucherDto(Integer voucherId, Integer voucherTypeId) {}

    Optional<ReservationVoucherDto> findReservationVoucher(
            int reservationId, int memberId, Connection conn)
            throws PersistenceException;

    int addCompensation(int cancellationId, int voucherId,
                        Connection conn) throws PersistenceException;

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

    List<VoucherDto> findByPurchaseIds(
            Collection<Integer> puchaseIds,
            Connection conn
    ) throws PersistenceException;

    Optional<VoucherDto> findById(int id, Connection conn);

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

    long countCompensationUsesByVoucherId(
            int voucherId,
            Connection conn
    ) throws PersistenceException;

    int addUse(
            int voucherId,
            int facilityId,
            Connection conn
    ) throws PersistenceException;

    int refundReservationUse(int reservationId, int memberId, Connection conn)
            throws PersistenceException;

    int addReservationUse(
            int voucherId,
            int facilityId,
            int reservationId,
            int memberId,
            Connection conn
    ) throws PersistenceException;
}
