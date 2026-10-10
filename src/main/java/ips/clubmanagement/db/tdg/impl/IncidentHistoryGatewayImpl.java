package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;

import java.sql.Connection;
import java.util.Properties;

public class IncidentHistoryGatewayImpl
        implements IncidentHistoryGateway {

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
}
