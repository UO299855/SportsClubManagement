package ips.clubmanagement.db.tdg.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.Properties;
import java.util.List;

public class RepairOrderGatewayImpl implements RepairOrderGateway {
    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/repairOrder.properties");

    @Override
    public int add(int incidentId, int employeeId, LocalDateTime startsAt, LocalDateTime estimatedEndAt,
                   BigDecimal estimatedPersonHours, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("repairOrder.insert"), conn,
                incidentId, employeeId, Timestamp.valueOf(startsAt), Timestamp.valueOf(estimatedEndAt), estimatedPersonHours);
    }

    @Override
    public boolean hasActiveForFacility(int facilityId, Connection conn) throws PersistenceException {
        try {
            Number count = new QueryRunner().query(conn, QUERIES.getProperty("repairOrder.hasActiveForFacility"),
                    new ScalarHandler<Number>(), facilityId);
            return count.longValue() > 0;
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public boolean hasOverlappingForFacility(int facilityId, LocalDateTime start, LocalDateTime end, Connection conn)
            throws PersistenceException {
        try {
            Number count = new QueryRunner().query(conn, QUERIES.getProperty("repairOrder.hasOverlappingForFacility"),
                    new ScalarHandler<Number>(), facilityId, Timestamp.valueOf(end), Timestamp.valueOf(start));
            return count.longValue() > 0;
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public List<FacilityRepairDto> findOpenForFacilityOn(int facilityId, LocalDate date, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(FacilityRepairDto.class,
                QUERIES.getProperty("repairOrder.findOpenForFacilityOn"), conn,
                facilityId, Timestamp.valueOf(date.plusDays(1).atStartOfDay()),
                Timestamp.valueOf(date.atStartOfDay()));
    }

    @Override
    public Integer findFacilityId(int repairOrderId, Connection conn) throws PersistenceException {
        try {
            return new QueryRunner().query(conn, QUERIES.getProperty("repairOrder.findFacilityId"),
                    new ScalarHandler<Integer>(), repairOrderId);
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public Integer findIncidentId(int repairOrderId, Connection conn) throws PersistenceException {
        try {
            return new QueryRunner().query(conn, QUERIES.getProperty("repairOrder.findIncidentId"),
                    new ScalarHandler<Integer>(), repairOrderId);
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public List<OpenOrderDto> findOpenByIncident(int incidentId, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(OpenOrderDto.class, QUERIES.getProperty("repairOrder.findOpenByIncident"),
                conn, incidentId);
    }

    @Override
    public String lockStatus(int repairOrderId, Connection conn) throws PersistenceException {
        try {
            return new QueryRunner().query(conn, QUERIES.getProperty("repairOrder.lockStatus"),
                    new ScalarHandler<String>(), repairOrderId);
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public int addExtension(int repairOrderId, int employeeId, BigDecimal additionalPersonHours, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("repairOrder.insertExtension"), conn,
                repairOrderId, employeeId, additionalPersonHours);
    }

    @Override
    public EstimateDto findEstimate(int repairOrderId, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(EstimateDto.class, QUERIES.getProperty("repairOrder.findEstimate"),
                conn, repairOrderId).stream().findFirst().orElseThrow();
    }

    @Override
    public void updateEstimatedEnd(int repairOrderId, LocalDateTime estimatedEndAt, Connection conn)
            throws PersistenceException {
        AppDatabase.executeUpdate(QUERIES.getProperty("repairOrder.updateEstimatedEnd"), conn,
                Timestamp.valueOf(estimatedEndAt), repairOrderId);
    }

    @Override
    public int closeByEmployee(int repairOrderId, int employeeId, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("repairOrder.closeByEmployee"),
                conn, repairOrderId, employeeId);
    }

    @Override
    public List<DueOrderDto> findDue(Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(DueOrderDto.class, QUERIES.getProperty("repairOrder.findDue"), conn);
    }

    @Override
    public int closeIfDue(int repairOrderId, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("repairOrder.closeIfDue"), conn, repairOrderId);
    }
}
