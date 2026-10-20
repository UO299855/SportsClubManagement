package ips.clubmanagement.db.tdg.schedule;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface ScheduleGateway {

    record ScheduleDto(
            Integer id,
            Integer employeeId,
            LocalDate startDate,
            LocalDate endDate,
            String shiftType,
            LocalTime mondayStart,
            LocalTime tuesdayStart,
            LocalTime wednesdayStart,
            LocalTime thursdayStart,
            LocalTime fridayStart,
            LocalTime saturdayStart,
            LocalTime sundayStart
    ) {}

    Optional<ScheduleDto> findById(int id, Connection conn) throws PersistenceException;
    List<ScheduleDto> findByEmployeeId(int employeeId, Connection conn) throws PersistenceException;
    int insert(ScheduleDto schedule, Connection conn) throws PersistenceException;
    boolean update(ScheduleDto schedule, Connection conn) throws PersistenceException;
    boolean delete(int id, Connection conn) throws PersistenceException;
    List<ScheduleDto> findAll(Connection conn) throws PersistenceException;
    List<ScheduleDto> findByEmployeeIds(List<Integer> employeeIds, Connection conn) throws PersistenceException;
    List<ScheduleDto> findByTeamId(int teamId, Connection conn) throws PersistenceException;
}