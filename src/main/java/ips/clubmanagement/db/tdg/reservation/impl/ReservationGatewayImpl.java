package ips.clubmanagement.db.tdg.reservation.impl;

import java.sql.Connection;
import java.time.LocalDate;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class ReservationGatewayImpl implements ReservationGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/reservation.properties");

    @Override
    public java.util.Optional<CancellationReservationDto> findForCancellation(
            int reservationId, Connection conn) throws PersistenceException {
        var reservation = AppDatabase.executeQueryPojo(
                CancellationReservationDto.class,
                QUERIES.getProperty("reservation.findForCancellation"),
                conn, reservationId
        ).stream().findFirst();
        // Tanto el plazo voluntario como el inicio de la actividad se evalúan con los bloqueos adquiridos.
        reservation.ifPresent(target -> lockForBooking(target.facilityId(),
                findParticipants(reservationId, conn).stream().map(ParticipantDto::memberId).toList(), conn));
        return reservation;
    }

    @Override
    public List<ReservationIdDto> findOverlappingActiveReservations(
            int facilityId, LocalDateTime from, LocalDateTime to,
            Connection conn) throws PersistenceException {
        lockRow(QUERIES.getProperty("reservation.lockFacility"), facilityId, conn);
        return AppDatabase.executeQueryPojo(
                ReservationIdDto.class,
                QUERIES.getProperty("reservation.findOverlappingActive"),
                conn, facilityId, Timestamp.valueOf(to), Timestamp.valueOf(from));
    }

    @Override
    public List<ParticipantDto> findParticipants(
            int reservationId, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(
                ParticipantDto.class,
                QUERIES.getProperty("reservation.findParticipants"),
                conn, reservationId
        );
    }

    @Override
    public int removeMember(int reservationId, int memberId,
                            Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservation.removeMember"),
                conn, reservationId, memberId
        );
    }

    @Override
    public List<MemberReservationRowDto> findMemberReservationRows(
            int memberId, Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                MemberReservationRowDto.class,
                QUERIES.getProperty("reservation.findMemberReservationRows"),
                conn, memberId
        );
    }

    @Override
    public int setOrganizer(
            int reservationId, int organizerMemberId, Connection conn)
            throws PersistenceException {

        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservation.setOrganizer"),
                conn, organizerMemberId, reservationId
        );
    }

    @Override
    public List<ReservationDto> findByMemberId(int memberId, Connection conn) {
        String query = QUERIES.getProperty("reservation.findByMemberId");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                memberId
        );
    }

    @Override
    public List<ReservationDto> findByFacilityId(int facilityId, Connection conn) {
        String query = QUERIES.getProperty("reservation.findByFacilityId");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                facilityId
        );
    }

    @Override
    public List<ReservationDto> findInInterval(LocalDate start, LocalDate end, Connection conn) {
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23, 59,59);

        String query = QUERIES.getProperty("reservation.findInInterval");
        return AppDatabase.executeQueryPojo(
                ReservationDto.class,
                query,
                conn,
                startTime,
                endTime
        );
    }

    @Override
    public void lockForBooking(int facilityId, List<Integer> memberIds,
                               Connection conn) throws PersistenceException {

        lockRow(QUERIES.getProperty("reservation.lockFacility"), facilityId, conn);
        for (Integer memberId : memberIds.stream().sorted().toList()) {
            lockRow(QUERIES.getProperty("reservation.lockMember"), memberId, conn);
        }
    }

    private void lockRow(String query, int id, Connection conn)
            throws PersistenceException {

        try (PreparedStatement statement = conn.prepareStatement(query)) {
            statement.setInt(1, id);

            try (ResultSet result = statement.executeQuery()) {
                if (!result.next()) {
                    throw new PersistenceException("Missing row to lock: " + id);
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public int add(int facilityId, LocalDateTime start,
                   int durationHours,
                   Connection conn) throws PersistenceException {

        return AppDatabase.executeInsert(
                QUERIES.getProperty("reservation.insert"),
                conn,
                facilityId,
                Timestamp.valueOf(start),
                durationHours
        );
    }

    @Override
    public int addMember(int reservationId, int memberId,
                         Connection conn) throws PersistenceException {

        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservation.insertMember"),
                conn,
                reservationId,
                memberId
        );
    }
}
