package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.IncidentCommentGateway;

import java.sql.Connection;
import java.util.Properties;

public class IncidentCommentGatewayImpl
        implements IncidentCommentGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/incidentComment.properties");

    @Override
    public void add(
            int incidentId,
            int authorId,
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
}
