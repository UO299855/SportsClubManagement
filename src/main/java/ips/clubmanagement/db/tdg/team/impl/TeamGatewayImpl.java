package ips.clubmanagement.db.tdg.team.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.team.TeamGateway;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.Stream;

public class TeamGatewayImpl implements TeamGateway {

    private static final String QUERIES_FILE = "src/main/resources/queries/team.properties";
    private static final Properties QUERIES = PropertiesUtil.loadFromFile(QUERIES_FILE);

    @Override
    public Optional<TeamDto> findById(int id, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("team.findById");
        List<TeamDto> dtos = AppDatabase.executeQueryPojo(TeamDto.class, query, conn, id);
        return dtos.stream().findFirst();
    }

    @Override
    public List<TeamDto> findAll(Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("team.findAll");
        return AppDatabase.executeQueryPojo(TeamDto.class, query, conn);
    }

    @Override
    public int insert(TeamDto team, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("team.insert");
        return AppDatabase.executeInsert(query, conn, team.name());
    }

    @Override
    public boolean update(TeamDto team, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("team.update");
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                team.name(),
                team.id()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("team.delete");
        int rowsAffected = AppDatabase.executeUpdate(query, conn, id);
        return rowsAffected > 0;
    }

    @Override
    public boolean updateEmployees(int teamId, List<Integer> employeeIds, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(
                QUERIES, "team.updateEmployees", employeeIds
        );
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                // Fill out query parameters
                Stream.concat(
                        Stream.of(teamId),
                        employeeIds.stream()
                ).toArray()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean updateFacilities(int teamId, List<Integer> facilityIds, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(
                QUERIES, "team.updateFacilities", facilityIds
        );
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                // Fill out query parameters
                Stream.concat(
                        Stream.of(teamId),
                        facilityIds.stream()
                ).toArray()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean leaveEmployeesTeamless(List<Integer> employeeIds, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(
                QUERIES, "team.leaveEmployeesTeamless", employeeIds
        );
        int rowsAffected = AppDatabase.executeUpdate(query, conn, employeeIds.toArray());
        return rowsAffected > 0;
    }
}