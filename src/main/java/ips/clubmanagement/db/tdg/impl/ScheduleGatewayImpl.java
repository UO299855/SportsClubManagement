package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.ScheduleGateway;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class ScheduleGatewayImpl implements ScheduleGateway {

    private static final String QUERIES_FILE = "src/main/resources/queries/schedule.properties";
    private static final Properties QUERIES = PropertiesUtil.loadFromFile(QUERIES_FILE);

    @Override
    public Optional<ScheduleDto> findById(int id, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.findById");
        List<ScheduleDto> dtos = AppDatabase.executeQueryPojo(ScheduleDto.class, query, conn, id);
        return dtos.stream().findFirst();
    }

    @Override
    public List<ScheduleDto> findByEmployeeId(int employeeId, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.findByEmployeeId");
        return AppDatabase.executeQueryPojo(ScheduleDto.class, query, conn, employeeId);
    }

    @Override
    public int insert(ScheduleDto schedule, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.insert");
        return AppDatabase.executeInsert(query, conn,
                schedule.employeeId(),
                schedule.startDate(),
                schedule.endDate(),
                schedule.shiftType(),
                schedule.mondayStart(),
                schedule.tuesdayStart(),
                schedule.wednesdayStart(),
                schedule.thursdayStart(),
                schedule.fridayStart(),
                schedule.saturdayStart(),
                schedule.sundayStart()
        );
    }

    @Override
    public boolean update(ScheduleDto schedule, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.update");
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                schedule.employeeId(),
                schedule.startDate(),
                schedule.endDate(),
                schedule.shiftType(),
                schedule.mondayStart(),
                schedule.tuesdayStart(),
                schedule.wednesdayStart(),
                schedule.thursdayStart(),
                schedule.fridayStart(),
                schedule.saturdayStart(),
                schedule.sundayStart(),
                schedule.id()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.delete");
        int rowsAffected = AppDatabase.executeUpdate(query, conn, id);
        return rowsAffected > 0;
    }

    @Override
    public List<ScheduleDto> findAll(Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("schedule.findAll");
        return AppDatabase.executeQueryPojo(ScheduleDto.class, query, conn);
    }

    @Override
    public List<ScheduleDto> findByEmployeeIds(List<Integer> employeeIds, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(QUERIES, "schedule.findByEmployeeIds", employeeIds);
        return AppDatabase.executeQueryPojo(ScheduleDto.class, query, conn, employeeIds.toArray());
    }

    @Override
    public List<ScheduleDto> findByTeamIds(List<Integer> teamIds, Connection conn) throws PersistenceException {
        String query = PropertiesUtil.fillPlaceholders(QUERIES, "schedule.findByTeamIds", teamIds);
        return AppDatabase.executeQueryPojo(ScheduleDto.class, query, conn, teamIds.toArray());
    }
}