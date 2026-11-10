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

        // Consistent lock order prevents circular waits
        for (Integer memberId : memberIds.stream().sorted().toList()) {
            lockRow(QUERIES.getProperty("reservation.lockMember"), memberId, conn);
        }

        lockRow(QUERIES.getProperty("reservation.lockFacility"), facilityId, conn);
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

        // Save the reservation and get its ID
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

        // Store one participant for this reservation
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservation.insertMember"),
                conn,
                reservationId,
                memberId
        );
    }
}