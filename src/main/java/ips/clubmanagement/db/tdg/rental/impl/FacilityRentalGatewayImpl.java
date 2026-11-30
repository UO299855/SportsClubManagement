package ips.clubmanagement.db.tdg.rental.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.rental.FacilityRentalGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class FacilityRentalGatewayImpl implements FacilityRentalGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/facilityRental.properties");

    @Override
    public int add(RentalDto rental, Connection conn) throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("facilityRental.insert"), conn,
                rental.facilityId(), rental.externalCustomerId(), rental.createdByEmployeeId(),
                Timestamp.valueOf(rental.start()), Timestamp.valueOf(rental.end()),
                rental.usagePrice(), rental.compensationAmount(),
                rental.singleUsePrice(), rental.depositAmount(), rental.status(), rental.depositStatus());
    }

    @Override
    public Optional<RentalDto> findById(int id, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(RentalDto.class,
                QUERIES.getProperty("facilityRental.selectBase") + " WHERE fr.id = ?", conn, id)
                .stream().findFirst();
    }

    @Override
    public List<RentalDto> find(Integer facilityId, LocalDate date, String status, Connection conn)
            throws PersistenceException {
        StringBuilder sql = new StringBuilder(QUERIES.getProperty("facilityRental.selectBase"));
        List<String> conditions = new ArrayList<>();
        List<Object> params = new ArrayList<>();
        if (facilityId != null) {
            conditions.add("fr.facility_id = ?");
            params.add(facilityId);
        }
        if (date != null) {
            conditions.add("fr.start_datetime >= ? AND fr.start_datetime < ?");
            params.add(Timestamp.valueOf(date.atStartOfDay()));
            params.add(Timestamp.valueOf(date.plusDays(1).atStartOfDay()));
        }
        if (status != null && !status.isBlank()) {
            conditions.add("fr.status = ?");
            params.add(status);
        }
        if (!conditions.isEmpty()) {
            sql.append(" WHERE ").append(String.join(" AND ", conditions));
        }
        sql.append(" ORDER BY fr.start_datetime DESC, fr.id DESC");
        return AppDatabase.executeQueryPojo(RentalDto.class, sql.toString(), conn, params.toArray());
    }

    @Override
    public List<RentalDto> findOverlappingActive(int facilityId, LocalDateTime from, LocalDateTime to,
                                                 Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(RentalDto.class,
                QUERIES.getProperty("facilityRental.selectBase")
                        + " WHERE fr.facility_id = ? AND fr.status IN ('CONFIRMED', 'PENDING_INSPECTION')"
                        + " AND fr.start_datetime < ? AND fr.end_datetime > ?"
                        + " ORDER BY fr.start_datetime, fr.id",
                conn, facilityId, Timestamp.valueOf(to), Timestamp.valueOf(from));
    }

    @Override
    public boolean hasActiveOverlap(int facilityId, LocalDateTime from, LocalDateTime to, Connection conn)
            throws PersistenceException {
        List<CountDto> result = AppDatabase.executeQueryPojo(CountDto.class,
                QUERIES.getProperty("facilityRental.hasActiveOverlap"), conn, facilityId,
                Timestamp.valueOf(to), Timestamp.valueOf(from));
        return !result.isEmpty() && result.get(0).total() != null && result.get(0).total() > 0;
    }

    @Override
    public boolean lockFacility(int facilityId, Connection conn) throws PersistenceException {
        return lockResource("facilityRental.lockFacility", facilityId, conn);
    }

    @Override
    public boolean lockById(int rentalId, Connection conn) throws PersistenceException {
        return lockResource("facilityRental.lockById", rentalId, conn);
    }

    private boolean lockResource(String queryName, int id, Connection conn) throws PersistenceException {
        try {
            return new QueryRunner().query(conn, QUERIES.getProperty(queryName),
                    new ScalarHandler<Integer>(), id) != null;
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    @Override
    public int markDueForInspection(LocalDateTime now, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("facilityRental.markDueForInspection"), conn, now);
    }

    @Override
    public int completeInspection(int rentalId, String inspectionResult, String depositStatus, int employeeId,
                                  LocalDateTime closedAt, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("facilityRental.completeInspection"), conn,
                inspectionResult, depositStatus, employeeId, closedAt, rentalId);
    }

    @Override
    public int cancel(int rentalId, String reason, int referenceId, LocalDateTime cancelledAt, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("facilityRental.cancel"), conn,
                cancelledAt, reason, referenceId, cancelledAt, rentalId);
    }

    @Override
    public void addRefund(int rentalId, BigDecimal usageAmount, BigDecimal depositAmount, Connection conn) {
        AppDatabase.executeUpdate(QUERIES.getProperty("facilityRental.addRefund"), conn,
                rentalId, usageAmount, depositAmount);
    }

    @Override
    public List<RefundDto> findPendingRefunds(Connection conn) {
        return AppDatabase.executeQueryPojo(RefundDto.class,
                QUERIES.getProperty("facilityRental.findPendingRefunds") + " ORDER BY r.requested_at, r.id", conn);
    }

    @Override
    public Optional<RefundDto> findPendingRefund(int rentalId, Connection conn) {
        return AppDatabase.executeQueryPojo(RefundDto.class,
                QUERIES.getProperty("facilityRental.findPendingRefunds") + " AND r.rental_id = ?",
                conn, rentalId).stream().findFirst();
    }

    @Override
    public int approveRefund(int rentalId, int employeeId, LocalDateTime approvedAt, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("facilityRental.approveRefund"), conn,
                approvedAt, employeeId, rentalId);
    }
}
