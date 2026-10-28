package ips.clubmanagement.db.tdg.receipt;

import java.time.LocalDate;

public interface ReceiptGateway {
    record ReceiptDto(
            Integer id,
            Integer course_id,
            Integer client_id,
            LocalDate startDate,
            LocalDate endDate,
            String type,
            String status
    ) {}


}
