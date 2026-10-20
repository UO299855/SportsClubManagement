
package ips.clubmanagement.db.tdg.leave_request;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface LeaveRequestGateway {

    record LeaveRequestDto(
            Integer id,
            Integer employeeId,
            LocalDate startDate,
            LocalDate endDate,
            String type,
            String status
    ) {}

    Optional<LeaveRequestDto> findById(int id, Connection conn) throws PersistenceException;

    List<LeaveRequestDto> findByEmployeeId(int employeeId, Connection conn) throws PersistenceException;

    List<LeaveRequestDto> findOverlappingByEmployeeId(
            int employeeId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn
    ) throws PersistenceException;

    List<LeaveRequestDto> findByTeamIdAndDateRange(
            int teamId,
            LocalDate startDate,
            LocalDate endDate,
            Connection conn
    ) throws PersistenceException;

    int insert(LeaveRequestDto request, Connection conn) throws PersistenceException;

    boolean updateStatus(int id, String status, Connection conn) throws PersistenceException;

    List<LeaveRequestDto> findPendingByTeamId(int teamId, Connection conn) throws PersistenceException;

    List<LeaveRequestDto> findAllPending(Connection conn) throws PersistenceException;
}
