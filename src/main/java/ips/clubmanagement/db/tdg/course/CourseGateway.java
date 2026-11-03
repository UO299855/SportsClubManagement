package ips.clubmanagement.db.tdg.course;

import ips.clubmanagement.db.exception.PersistenceException;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface CourseGateway {

    record CourseCapacityDto(LocalDate startDate, LocalDate endDate,
                             LocalTime startTime, LocalTime endTime, Integer maxPlaces,
                             Boolean monday, Boolean tuesday, Boolean wednesday,
                             Boolean thursday, Boolean friday, Boolean saturday) {}

    record CourseSummaryDto(Integer id, String name) {}

    List<CourseCapacityDto> findOverlapping(int facilityId, LocalDate startDate, LocalDate endDate,
                                           LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException;

    List<CourseSummaryDto> findAll(Connection conn) throws PersistenceException;
}
