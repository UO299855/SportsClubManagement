package ips.clubmanagement.persistence.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbException;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.persistence.incident.IncidentGateway;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

public class IncidentGatewayImpl implements IncidentGateway {

    private static final String FIND_EXISTING =
            "select id from incident "
                    + "where facility_id = ? "
                    + "and type = ? "
                    + "and status <> 'CLOSED' "
                    + "and created_at >= CURRENT_DATE "
                    + "and created_at < DATEADD('DAY', 1, CURRENT_DATE)";

    private static final String INSERT =
            "insert into incident "
                    + "(facility_id, creator_id, assignee_id, type, status, description, created_at) "
                    + "values (?, ?, null, ?, ?, ?, CURRENT_TIMESTAMP)";

    private static final String ASSIGN =
            "update incident "
                    + "set assignee_id = ?, status = 'ASSIGNED' "
                    + "where id = ?";

    private static final String SET_ASSIGNED =
            "update incident "
                    + "set status = 'ASSIGNED' "
                    + "where id = ?";

    private static final String FIND_BY_CREATOR =
            "select i.id, f.name, i.type, i.status, i.description, i.created_at "
                    + "from incident i "
                    + "join facility f on f.id = i.facility_id "
                    + "where i.creator_id = ? "
                    + "order by i.created_at desc";

    private static final String FIND_STATUS_IF_CREATOR =
            "select status "
                    + "from incident "
                    + "where id = ? and creator_id = ?";

    private final AppDatabase db = new AppDatabase();


    @Override
    public Integer findExisting(
            int facilityId,
            IncidentType type) {

        List<Object[]> result =
                db.executeQueryArray(
                        FIND_EXISTING,
                        facilityId,
                        type.name()
                );

        if (result.isEmpty()) {
            return null;
        }

        return ((Number) result.get(0)[0]).intValue();
    }


    @Override
    public int add(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description) {

        try (
                Connection conn = db.getConnection();

                PreparedStatement pst =
                        conn.prepareStatement(
                                INSERT,
                                Statement.RETURN_GENERATED_KEYS
                        )
        ) {

            pst.setInt(1, facilityId);
            pst.setInt(2, creatorId);
            pst.setString(3, type.name());
            pst.setString(4, "OPEN");
            pst.setString(5, description);

            pst.executeUpdate();

            try (ResultSet keys = pst.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getInt(1);
                }

                throw new AppDbException(
                        "Could not obtain generated incident id"
                );
            }

        } catch (SQLException e) {
            throw new AppDbException(e);
        }
    }


    @Override
    public void assign(
            int incidentId,
            int employeeId) {

        db.executeUpdate(
                ASSIGN,
                employeeId,
                incidentId
        );
    }


    @Override
    public void setAssigned(int incidentId) {

        db.executeUpdate(
                SET_ASSIGNED,
                incidentId
        );
    }


    @Override
    public List<Object[]> findByCreator(int employeeId) {

        return db.executeQueryArray(
                FIND_BY_CREATOR,
                employeeId
        );
    }


    @Override
    public String findStatusIfCreator(
            int incidentId,
            int employeeId) {

        List<Object[]> result =
                db.executeQueryArray(
                        FIND_STATUS_IF_CREATOR,
                        incidentId,
                        employeeId
                );

        if (result.isEmpty()) {
            return null;
        }

        return (String) result.get(0)[0];
    }
}
