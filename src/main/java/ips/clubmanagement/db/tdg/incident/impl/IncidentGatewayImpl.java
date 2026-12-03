package ips.clubmanagement.db.tdg.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;
import org.apache.commons.dbutils.handlers.ScalarHandler;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class IncidentGatewayImpl implements IncidentGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/incident.properties");

    @Override
    public List<IncidentRecord> findAll(Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.findAll");
        return AppDatabase.executeQueryPojo(IncidentRecord.class, sql, conn);
    }

    @Override
    public List<IncidentRecord> findDuring(LocalDate start, LocalDate end, Connection conn) throws PersistenceException {
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);
        var sql = QUERIES.getProperty("incident.findDuring");
        return AppDatabase.executeQueryPojo(
                IncidentRecord.class,
                sql,
                conn,
                startTime,
                endTime);
    }

    @Override
    public Integer findExisting(
            int facilityId,
            IncidentType type,
            Connection conn) throws PersistenceException {

        try {
            QueryRunner runner = new QueryRunner();

            List<Object[]> result = runner.query(
                    conn,
                    QUERIES.getProperty("incident.findExisting"),
                    new ArrayListHandler(),
                    facilityId,
                    type.name()
            );

            if (result.isEmpty()) {
                return null;
            }

            return ((Number) result.get(0)[0]).intValue();

        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }


    @Override
    public int add(
            int creatorId,
            int facilityId,
            IncidentType type,
            String description,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeInsert(
                QUERIES.getProperty("incident.insert"),
                conn,
                facilityId,
                creatorId,
                type.name(),
                "OPEN",
                description
        );
    }


    @Override
    public void addReporter(int incidentId, int employeeId, Connection conn) throws PersistenceException {
        AppDatabase.executeUpdate(
                QUERIES.getProperty("incidentReporter.insert"),
                conn,
                incidentId,
                employeeId
        );
    }

    @Override
    public void assign(
            int incidentId,
            int employeeId,
            Connection conn) throws PersistenceException {

        AppDatabase.executeUpdate(
                QUERIES.getProperty("incident.assign"),
                conn,
                employeeId,
                incidentId
        );
    }

    @Override
    public List<IncidentSnapshotDto> findSnapshotsInTimeInterval(
            LocalDate start,
            LocalDate end,
            Connection conn) throws PersistenceException {

        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);

        return AppDatabase.executeQueryPojo(
                IncidentSnapshotDto.class,
                QUERIES.getProperty("incident.findSnapshotsInTimeInterval"),
                conn,
                endTime,   // ? 1: Para el filtro del sub-select (h.created_at <= ?)
                startTime, // ? 2: Filtro inicio (i.created_at >= ?)
                endTime    // ? 3: Filtro fin (i.created_at <= ?)
        );
    }


    @Override
    public void setAssigned(
            int incidentId,
            Connection conn) throws PersistenceException {

        AppDatabase.executeUpdate(
                QUERIES.getProperty("incident.setAssigned"),
                conn,
                incidentId
        );
    }


    @Override
    public List<IncidentDto> findByCreator(
            int employeeId,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                IncidentDto.class,
                QUERIES.getProperty("incident.findByCreator"),
                conn,
                employeeId, employeeId
        );
    }


    @Override
    public String findStatusIfCreator(
            int incidentId,
            int employeeId,
            Connection conn) throws PersistenceException {

        try {
            QueryRunner runner = new QueryRunner();

            List<Object[]> result = runner.query(
                    conn,
                    QUERIES.getProperty("incident.findStatusIfCreator"),
                    new ArrayListHandler(),
                    incidentId,
                    employeeId, employeeId
            );

            if (result.isEmpty()) {
                return null;
            }

            return (String) result.get(0)[0];

        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public List<IncidentDto> findByAssignee(int employeeId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.findByAssignee");

        return AppDatabase.executeQueryPojo(IncidentDto.class, sql, conn, employeeId);
    }

    @Override
    public String findStatusIfAssignee(int incidentId, int employeeId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.findStatusIfAssignee");
        try {
            QueryRunner runner = new QueryRunner();
            List<Object[]> result = runner.query(conn, sql, new ArrayListHandler(), incidentId, employeeId);

            if(result.isEmpty()){
                return null;
            }

            return (String) result.get(0)[0];
        } catch (SQLException e){
            throw new PersistenceException(e);
        }
    }

    @Override
    public String lockStatusIfAssignee(int incidentId, int employeeId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.findStatusIfAssignee") + " FOR UPDATE";
        try {
            return new QueryRunner().query(conn, sql, new ScalarHandler<String>(), incidentId, employeeId);
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public int updateStatusIfAssigned(int incidenId, int employeeId, String newStatus, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.updateStatusIfAssigned");
        try {
            QueryRunner runner = new QueryRunner();
            return runner.update(conn, sql, newStatus, incidenId, employeeId);

        } catch (SQLException e){
            throw new PersistenceException(e);
        }
    }

    @Override
    public Optional<IncidentRecord> findById(int incidentId, Connection conn) throws PersistenceException {
        String sql = QUERIES.getProperty("incident.findById");
        List<IncidentRecord> incidents = AppDatabase.executeQueryPojo(IncidentRecord.class, sql, conn, incidentId);
        if (incidents.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(incidents.get(0));
    }


    @Override
    public List<AdminIncidentDto> findForAdmin(
            LocalDate date,
            IncidentType type,
            Integer creatorId,
            Integer assigneeId,
            Connection conn) throws PersistenceException {

        StringBuilder sql = new StringBuilder(
                QUERIES.getProperty("incident.findForAdmin"));

        List<Object> params = new ArrayList<>();

        // Filtrar por fecha
        if (date != null) {
            sql.append(" AND i.created_at >= ?");
            sql.append(" AND i.created_at < ?");

            params.add(Timestamp.valueOf(
                    date.atStartOfDay()));

            params.add(Timestamp.valueOf(
                    date.plusDays(1).atStartOfDay()));
        }

        // Filtrar por tipo
        if (type != null) {
            sql.append(" AND i.type = ?");
            params.add(type.name());
        }

        // Filtrar por creador
        if (creatorId != null) {
            sql.append(" AND i.creator_id = ?");
            params.add(creatorId);
        }

        // Filtrar por responsable
        if (assigneeId != null) {
            sql.append(" AND i.assignee_id = ?");
            params.add(assigneeId);
        }

        // Ordenar de más recientes a más antiguas
        sql.append(" ORDER BY i.created_at DESC, i.id DESC");

        // Sin filtros, mostrar las últimas 10
        if (date == null && type == null
                && creatorId == null && assigneeId == null) {

            sql.append(" LIMIT 10");
        }

        return AppDatabase.executeQueryPojo(
                AdminIncidentDto.class,
                sql.toString(),
                conn,
                params.toArray()
        );
    }


    @Override
    public Optional<AdminIncidentDto> findDetailsForAdmin(
            int incidentId,
            Connection conn) throws PersistenceException {

        String sql = QUERIES.getProperty("incident.findForAdmin")
                + " AND i.id = ?";

        List<AdminIncidentDto> result =
                AppDatabase.executeQueryPojo(
                        AdminIncidentDto.class,
                        sql,
                        conn,
                        incidentId
                );

        return result.stream().findFirst();
    }

    @Override
    public int reassign(
            int incidentId,
            Integer newEmployeeId,
            String newStatus,
            String previousStatus,
            Connection conn) throws PersistenceException {

        return AppDatabase.executeUpdate(
                QUERIES.getProperty("incident.reassign"),
                conn,
                newEmployeeId,
                newStatus,
                incidentId,
                previousStatus
        );
    }




}
