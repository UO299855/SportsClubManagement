package ips.clubmanagement.persistence.incidenthistory.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.persistence.incidenthistory.IncidentHistoryGateway;

public class IncidentHistoryGatewayImpl
        implements IncidentHistoryGateway {

    private static final String ADD =
            "insert into incident_history "
                    + "(incident_id, author_id, change_type, "
                    + "previous_value, new_value, created_at) "
                    + "values (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";

    private final AppDatabase db =
            new AppDatabase();

    @Override
    public void add(
            int incidentId,
            Integer authorId,
            String changeType,
            String previousValue,
            String newValue) {

        db.executeUpdate(
                ADD,
                incidentId,
                authorId,
                changeType,
                previousValue,
                newValue
        );
    }
}