package ips.clubmanagement.db.tdg.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

public class IncidentHistoryGatewayImpl implements IncidentHistoryGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/incidentHistory.properties");

    @Override
    public void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue,
            Connection conn) throws PersistenceException {

        AppDatabase.executeUpdate(
                QUERIES.getProperty("incidentHistory.insert"),
                conn,
                incidentId,
                authorId,
                changeType,
                previousValue,
                newValue
        );
    }

    @Override
    public List<IncidentHistoryDto> findByIncidentId(int incidentId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incidentHistory.findByIncidentId");
        return AppDatabase.executeQueryPojo(IncidentHistoryDto.class, sql, conn, incidentId);
    }
}