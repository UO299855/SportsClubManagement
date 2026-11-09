package ips.clubmanagement.db.tdg.reservation;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ReservationGateway {
    record ReservationDto(
        int id,
        int memberId,
        int facilityId,
        LocalDateTime start,
        int durationHours
    ){}

    List<ReservationDto> findByMemberId(int memberId, Connection conn);
    List<ReservationDto> findByFacilityId(int facilityId, Connection conn);
    List<ReservationDto> findInInterval(LocalDate start, LocalDate end, Connection conn);
}
