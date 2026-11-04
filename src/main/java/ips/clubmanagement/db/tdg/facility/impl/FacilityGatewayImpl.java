package ips.clubmanagement.db.tdg.facility.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;

import java.util.*;

import java.sql.Connection;
import java.util.stream.Collectors;

public class FacilityGatewayImpl implements FacilityGateway {

    private final static Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/facility.properties");

    @Override
    public boolean exists(int facilityId, Connection conn) throws PersistenceException {
        return findById(facilityId, conn).isPresent();
    }

    @Override
    public Optional<FacilityDto> findById(int id, Connection conn) throws PersistenceException {
        return this.findByIds(
                List.of(id),
                conn
        ).stream().findFirst();
    }

    @Override
    public List<FacilityDto> findByIds(Collection<Integer> ids, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(QUERIES, "facility.findByIds", ids);
        return AppDatabase.executeQueryPojo(FacilityDto.class, query, conn, ids.toArray());
    }

    @Override
    public List<FacilityDto> findAll(Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.findAll");
        return AppDatabase.executeQueryPojo(FacilityDto.class, query, conn);
    }

    @Override
    public List<FacilityDto> findByTeamId(int teamId, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.findByTeamId");
        return AppDatabase.executeQueryPojo(FacilityDto.class, query, conn, teamId);
    }

    @Override
    public int insert(FacilityDto facility, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.insert");
        return AppDatabase.executeInsert(query, conn,
                facility.name(),
                facility.type(),
                facility.teamId(),
                facility.alias(),
                facility.capacity()
        );
    }

    @Override
    public boolean update(FacilityDto facility, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.update");
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                facility.name(),
                facility.type(),
                facility.teamId(),
                facility.alias(),
                facility.capacity(),
                facility.id() // Filter: WHERE id = ?
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.delete");
        int rowsAffected = AppDatabase.executeUpdate(query, conn, id);
        return rowsAffected > 0;
    }

    @Override
    public List<FacilityDto> findWithoutTeam(Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("facility.findWithoutTeam");
        return AppDatabase.executeQueryPojo(FacilityDto.class, query, conn);
    }

    @Override
    public Map<Integer, List<FacilityDto>> facilitiesByTeam(Connection conn) throws PersistenceException {
        List<FacilityDto> allDtos = this.findAll(conn);
        return allDtos.stream()
                .collect(Collectors.groupingBy(FacilityDto::teamId));
    }
}
