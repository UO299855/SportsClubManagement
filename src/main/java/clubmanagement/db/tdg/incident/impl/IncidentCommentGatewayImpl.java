package clubmanagement.db.tdg.incident.impl;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.util.PropertiesUtil;
import clubmanagement.db.tdg.incident.IncidentCommentGateway;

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