package ips.clubmanagement.db.tdg.reservation;

import ips.clubmanagement.model.entity.Reservation;

import java.sql.Connection;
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
}
