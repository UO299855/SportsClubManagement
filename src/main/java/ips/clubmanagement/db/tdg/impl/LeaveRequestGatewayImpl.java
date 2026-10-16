
package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.PropertiesUtil;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;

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
    public Optional<LeaveRequestDto> findById(int id, Connection conn)
            throws PersistenceException {
        String query = QUERIES.getProperty("leaveRequest.findById");

        List<LeaveRequestDto> requests =
                AppDatabase.executeQueryPojo(LeaveRequestDto.class, query, conn, id);

        return requests.stream().findFirst();
    }

    @Override
    public List<LeaveRequestDto> findByEmployeeId(
            int employeeId, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("leaveRequest.findByEmployeeId");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class, query, conn, employeeId);
    }

    @Override
    public List<LeaveRequestDto> findOverlappingByEmployeeId(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn
    ) throws PersistenceException {
        String query = QUERIES.getProperty(
                "leaveRequest.findOverlappingByEmployeeId");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class,
                query,
                conn,
                employeeId,
                endDate,
                startDate
        );
    }

    @Override
    public List<LeaveRequestDto> findByTeamIdAndDateRange(
            int teamId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn
    ) throws PersistenceException {
        String query = QUERIES.getProperty(
                "leaveRequest.findByTeamIdAndDateRange");

        return AppDatabase.executeQueryPojo(
                LeaveRequestDto.class,
                query,
                conn,
                teamId,
                endDate,
                startDate
        );
    }

    @Override
    public int insert(LeaveRequestDto request, Connection conn)
            throws PersistenceException {
        String query = QUERIES.getProperty("leaveRequest.insert");

        return AppDatabase.executeInsert(
                query,
                conn,
                request.employeeId(),
                request.startDate(),
                request.endDate(),
                request.type(),
                request.status()
        );
    }

    @Override
    public boolean updateStatus(
            int id, String status, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("leaveRequest.updateStatus");

        int rowsAffected = AppDatabase.executeUpdate(
                query, conn, status, id);

        return rowsAffected > 0;
    }
}
