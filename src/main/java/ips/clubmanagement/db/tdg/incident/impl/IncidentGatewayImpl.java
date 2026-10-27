package ips.clubmanagement.db.tdg.incident.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class IncidentGatewayImpl implements IncidentGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/incident.properties");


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
}
