package ips.clubmanagement.db.tdg.reservation;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ReservationGateway {
    record ReservationDto(
            int id,
            int memberId,
            int facilityId,
            LocalDateTime start,
            int durationHours
    ) {}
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

    record CancellationReservationDto(
            Integer id,
            int facilityId,
            String facilityType,
            LocalDateTime start,
            Integer durationHours,
            Integer organizerMemberId
    ) {}

    record ParticipantDto(Integer memberId) {}

    record ReservationIdDto(Integer id) {}

    List<ReservationIdDto> findOverlappingActiveReservations(
            int facilityId, LocalDateTime from, LocalDateTime to,
            Connection conn) throws PersistenceException;

    Optional<CancellationReservationDto> findForCancellation(
            int reservationId, Connection conn) throws PersistenceException;

    List<ParticipantDto> findParticipants(
            int reservationId, Connection conn) throws PersistenceException;

    int removeMember(int reservationId, int memberId, Connection conn)
            throws PersistenceException;

    List<ReservationDto> findByMemberId(int memberId, Connection conn);
    List<ReservationDto> findByFacilityId(int facilityId, Connection conn);
    List<ReservationDto> findInInterval(LocalDate start, LocalDate end, Connection conn);

    List<MemberReservationRowDto> findMemberReservationRows(
            int memberId, Connection conn
    ) throws PersistenceException;

    int setOrganizer(
            int reservationId, int organizerMemberId, Connection conn
    ) throws PersistenceException;

    void lockForBooking(
            int facilityId,
            List<Integer> memberIds,
            Connection conn
    ) throws PersistenceException;

    int add(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            Connection conn
    ) throws PersistenceException;

    int addMember(
            int reservationId,
            int memberId,
            Connection conn
    ) throws PersistenceException;
}
