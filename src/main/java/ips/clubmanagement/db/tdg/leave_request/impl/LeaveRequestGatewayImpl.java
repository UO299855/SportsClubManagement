
package ips.clubmanagement.db.tdg.leave_request.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class LeaveRequestGatewayImpl implements LeaveRequestGateway {

    private static final String QUERIES_FILE =
            "src/main/resources/queries/leaveRequest.properties";

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(QUERIES_FILE);

    @Override
    public Optional<LeaveRequestDto> findById(
            int id, Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.findById");

        List<LeaveRequestDto> requests =
                AppDatabase.executeQueryPojo(
                        LeaveRequestDto.class, query, conn, id);

        return requests.stream().findFirst();
    }

    @Override
    public List<LeaveRequestDto> findByEmployeeId(
            int employeeId, Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.findByEmployeeId");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class, query, conn, employeeId);
    }

    @Override
    public List<LeaveRequestDto> findOverlappingByEmployeeId(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn) throws PersistenceException {

        String query =
                getQuery("leaveRequest.findOverlappingByEmployeeId");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class,
                query,
                conn,
                employeeId,
                endDate,
                startDate);
    }

    @Override
    public List<LeaveRequestDto> findByTeamIdAndDateRange(
            int teamId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn) throws PersistenceException {

        String query =
                getQuery("leaveRequest.findByTeamIdAndDateRange");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class,
                query,
                conn,
                teamId,
                endDate,
                startDate);
    }

    @Override
    public List<LeaveRequestDto> findPendingByTeamId(
            int teamId, Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.findPendingByTeamId");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class, query, conn, teamId);
    }

    @Override
    public List<LeaveRequestDto> findAllPending(
            Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.findAllPending");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class, query, conn);
    }

    @Override
    public int insert(
            LeaveRequestDto request,
            Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.insert");

        return AppDatabase.executeInsert(
                query,
                conn,
                request.employeeId(),
                request.startDate(),
                request.endDate(),
                request.type(),
                request.status());
    }

    @Override
    public boolean updateStatus(
            int id,
            String status,
            Connection conn) throws PersistenceException {

        String query = getQuery("leaveRequest.updateStatus");

        int rowsAffected = AppDatabase.executeUpdate(
                query, conn, status, id);

        return rowsAffected > 0;
    }

    private String getQuery(String key) {
        String query = QUERIES.getProperty(key);

        if (query == null || query.isBlank()) {
            throw new PersistenceException(
                    "No se ha encontrado la consulta: " + key);
        }

        return query;
    }
}
