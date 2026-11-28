package ips.clubmanagement.db.tdg.course;

import ips.clubmanagement.db.exception.PersistenceException;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface CourseGateway {

    record CourseDto(Integer id,
            String name, String sport, String description, LocalDate startDate, LocalDate endDate,
                     LocalTime startTime, LocalTime endTime, Integer maxPlaces,
                     Integer trainerId, Integer facilityId, Boolean monday, Boolean tuesday,
                     Boolean wednesday, Boolean thursday, Boolean friday, Boolean saturday) {
        public boolean runsOn(DayOfWeek day) {
            return switch (day) {
                case MONDAY -> Boolean.TRUE.equals(monday);
                case TUESDAY -> Boolean.TRUE.equals(tuesday);
                case WEDNESDAY -> Boolean.TRUE.equals(wednesday);
                case THURSDAY -> Boolean.TRUE.equals(thursday);
                case FRIDAY -> Boolean.TRUE.equals(friday);
                case SATURDAY -> Boolean.TRUE.equals(saturday);
                case SUNDAY -> false;
            };
        }
    }

    record CourseCapacityDto(Integer id, LocalDate startDate, LocalDate endDate,
                             LocalTime startTime, LocalTime endTime, Integer maxPlaces,
                             Boolean monday, Boolean tuesday, Boolean wednesday,
                             Boolean thursday, Boolean friday, Boolean saturday) {
        public boolean runsOn(DayOfWeek day) {
            return switch (day) {
                case MONDAY -> monday;
                case TUESDAY -> tuesday;
                case WEDNESDAY -> wednesday;
                case THURSDAY -> thursday;
                case FRIDAY -> friday;
                case SATURDAY -> saturday;
                case SUNDAY -> false;
            };
        }
    }

    record CourseSummaryDto(Integer id, String name) {}

    Optional<CourseDto> findById(int id, Connection conn) throws PersistenceException;
    boolean lockCourse(int id, Connection conn) throws PersistenceException;

    List<CourseCapacityDto> findOverlapping(int facilityId, LocalDate startDate, LocalDate endDate,
                                           LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException;

    List<CourseCapacityDto> findTrainerOverlapping(int trainerId, LocalDate startDate, LocalDate endDate,
                                                  LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException;

    boolean lockFacility(int facilityId, Connection conn) throws PersistenceException;
    List<CourseDto> findByTrainerId(int trainerId, Connection conn) throws PersistenceException;
    boolean lockTrainer(int trainerId, Connection conn) throws PersistenceException;
    int insert(CourseDto course, Connection conn) throws PersistenceException;

    List<CourseSummaryDto> findAll(Connection conn) throws PersistenceException;
    List<CourseDto> findByFacilityOn(int facilityId, LocalDate date, Connection conn) throws PersistenceException;
    List<CourseDto> findByFacilityInDates(int facilityId, LocalDate start, LocalDate end, Connection conn)
            throws PersistenceException;
    boolean isSessionCancelled(int courseId, LocalDate date, Connection conn) throws PersistenceException;
    void cancelSession(int courseId, LocalDate date, int repairOrderId, Connection conn) throws PersistenceException;
    List<CourseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) throws PersistenceException;
}
