package ips.clubmanagement.db.tdg.reservation.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class ReservationCancellationGatewayImpl
        implements ReservationCancellationGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/reservationCancellation.properties");

    public record CountDto(Long total) { }

    @Override
    public int addVoluntaryRequest(int reservationId, int memberId,
                                   Connection conn) throws PersistenceException {
        return AppDatabase.executeInsert(
                QUERIES.getProperty("reservationCancellation.insertVoluntary"),
                conn, reservationId, memberId);
    }

    @Override
    public int addCompletedForced(int reservationId, int memberId,
                                  String reason, Connection conn)
            throws PersistenceException {
        if (!"MAINTENANCE".equals(reason)
                && !"COURSE".equals(reason)
                && !"THIRD_PARTY".equals(reason)) {
            throw new IllegalArgumentException("Invalid forced cancellation reason");
        }

        return AppDatabase.executeInsert(
                QUERIES.getProperty("reservationCancellation.insertForced"),
                conn, reservationId, memberId, reason);
    }

    @Override
    public List<CancellationDto> findByReservation(int reservationId,
                                                   Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(
                CancellationDto.class,
                QUERIES.getProperty("reservationCancellation.findByReservation"),
                conn, reservationId);
    }

    @Override
    public Optional<CancellationDto> findPending(int reservationId, int memberId,
                                                 Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(
                CancellationDto.class,
                QUERIES.getProperty("reservationCancellation.findPending"),
                conn, reservationId, memberId).stream().findFirst();
    }

    @Override
    public List<CancellationDto> findByMember(int memberId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(
                CancellationDto.class,
                QUERIES.getProperty("reservationCancellation.findByMember"),
                conn, memberId);
    }

    @Override
    public int complete(int cancellationId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservationCancellation.complete"),
                conn, cancellationId);
    }

    @Override
    public int withdraw(int cancellationId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservationCancellation.withdraw"),
                conn, cancellationId);
    }

    @Override
    public int expire(int cancellationId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeUpdate(
                QUERIES.getProperty("reservationCancellation.expire"),
                conn, cancellationId);
    }

    @Override
    public long countCompletedVoluntarySince(int memberId,
                                             LocalDateTime since,
                                             Connection conn)
            throws PersistenceException {
        if (since == null) {
            throw new IllegalArgumentException("Start of interval cannot be null");
        }

        List<CountDto> result = AppDatabase.executeQueryPojo(
                CountDto.class,
                QUERIES.getProperty("reservationCancellation.countCompletedVoluntarySince"),
                conn, memberId, Timestamp.valueOf(since));

        return result.get(0).total();
    }
}
