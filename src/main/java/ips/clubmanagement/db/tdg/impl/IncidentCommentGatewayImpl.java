package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

public class IncidentCommentGatewayImpl implements IncidentCommentGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/incidentComment.properties");

    @Override
    public void add(int incidentId, int authorId,
            String content,
            Connection conn) throws PersistenceException {

        AppDatabase.executeUpdate(
                QUERIES.getProperty("incidentComment.insert"),
                conn,
                incidentId,
                authorId,
                content
        );
    }

    @Override
    public List<Object[]> findIncidentId(int incidentId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incidentComment.findByIncidentId");
        try {
            QueryRunner runner = new QueryRunner();
            return runner.query(conn, sql, new ArrayListHandler(), incidentId);
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }
}
