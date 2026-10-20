package ips.clubmanagement.db.tdg.employee;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface EmployeeGateway {

    record EmployeeDto(
            Integer id,
            String name,
            String role,
            Boolean isActive,
            Integer vacationDays,
            Integer personalLeaveDays,
            Integer teamId,
            String teamName
    ) {

    }


    Optional<EmployeeDto> findById(int id, Connection conn) throws PersistenceException;
    boolean existsActive(int employeeId, Connection conn) throws PersistenceException;
    int findLeastBusyEmployee(int facilityId, Connection conn) throws PersistenceException;
    List<EmployeeDto> findAll(Connection conn) throws PersistenceException;
    List<EmployeeDto> findByTeamId(int teamId, Connection conn) throws PersistenceException;
    int insert(EmployeeDto employee, Connection conn) throws PersistenceException;
    boolean update(EmployeeDto employee, Connection conn)throws PersistenceException;
    boolean delete(int id, Connection conn)throws PersistenceException;
    List<EmployeeDto> findWithoutTeam(Connection conn) throws PersistenceException;
    List<EmployeeDto> findWithoutTeam(boolean leaveAdminsOut, Connection conn) throws PersistenceException;
}
