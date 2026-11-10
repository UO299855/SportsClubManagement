package ips.clubmanagement.db.tdg.reservation;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;

public interface ReservationGateway {

    record ReservationDto(
            int id,
            int memberId,
            int facilityId,
            LocalDateTime start,
            int durationHours
    ) {}

    // Cada fila representa un participante de una reserva del socio consultado.
    record MemberReservationRowDto(
            Integer id,
            String facilityName,
            String facilityType,
            LocalDateTime start,
            Integer durationHours,
            Integer organizerMemberId,
            String organizerName,
            Integer participantMemberId,
            String participantName
    ) {}

    List<MemberReservationRowDto> findMemberReservationRows(
            int memberId, Connection conn
    ) throws PersistenceException;

    int setOrganizer(
            int reservationId, int organizerMemberId, Connection conn
    ) throws PersistenceException;

    List<ReservationDto> findByMemberId(
            int memberId,
            Connection conn
    );

    List<ReservationDto> findByFacilityId(
            int facilityId,
            Connection conn
    );

    // Lock members and facility in the current reservation transaction
    void lockForBooking(
            int facilityId,
            List<Integer> memberIds,
            Connection conn
    ) throws PersistenceException;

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