package ips.clubmanagement.db.tdg.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;

import java.sql.Connection;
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
    public List<IncidentCommentDto> findIncidentId(int incidentId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incidentComment.findByIncidentId");
        return AppDatabase.executeQueryPojo(IncidentCommentDto.class, sql, conn, incidentId);
    }
}