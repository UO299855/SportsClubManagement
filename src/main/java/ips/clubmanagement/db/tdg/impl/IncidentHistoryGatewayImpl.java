package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;

import java.sql.Connection;
import java.sql.SQLException;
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
    public List<Object[]> findByIncidentId(int incidentId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incidentHistory.findByIncidentId");
        try {
            QueryRunner runner = new QueryRunner();
            return runner.query(conn, sql, new ArrayListHandler(), incidentId);
        } catch (SQLException e){
            throw new PersistenceException(e);
        }
    }
}
