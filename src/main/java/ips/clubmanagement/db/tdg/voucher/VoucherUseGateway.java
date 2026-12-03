package ips.clubmanagement.db.tdg.voucher;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface VoucherUseGateway {
    record VoucherUseDto(
            Integer id,
            Integer voucherId,
            Integer facilityId,
            LocalDateTime usedAt
    ){}

    List<VoucherUseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn);
    List<VoucherUseDto> findDuring(LocalDate start, LocalDate end, Connection conn);
}