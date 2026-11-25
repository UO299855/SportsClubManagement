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
import java.util.Properties;
import java.util.List;

public class RepairOrderGatewayImpl implements RepairOrderGateway {
    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/repairOrder.properties");

    @Override
    public int add(int incidentId, int employeeId, BigDecimal estimatedPersonHours, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("repairOrder.insert"), conn,
                incidentId, employeeId, estimatedPersonHours);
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
}
