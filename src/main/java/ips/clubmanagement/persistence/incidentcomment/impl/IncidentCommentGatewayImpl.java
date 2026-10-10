package ips.clubmanagement.persistence.incidentcomment.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.persistence.incidentcomment.IncidentCommentGateway;

public class IncidentCommentGatewayImpl
        implements IncidentCommentGateway {

    private static final String ADD =
            "insert into incident_comment "
                    + "(incident_id, author_id, content, created_at) "
                    + "values (?, ?, ?, CURRENT_TIMESTAMP)";

    private final AppDatabase db =
            new AppDatabase();

    @Override
    public void add(
            int incidentId,
            int authorId,
            String content) {

        db.executeUpdate(
                ADD,
                incidentId,
                authorId,
                content
        );
    }
}