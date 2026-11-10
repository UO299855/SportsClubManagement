package ips.clubmanagement.db.tdg.reservation;

import ips.clubmanagement.db.exception.PersistenceException;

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
    // Insert the reservation and return its generated ID
    int add(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            Connection conn
    ) throws PersistenceException;

    // Link a participant to the reservation
    int addMember(
            int reservationId,
            int memberId,
            Connection conn
    ) throws PersistenceException;
}
