package ips.clubmanagement.db.tdg.course.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Date;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class CourseGatewayImpl implements CourseGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/course.properties");

    @Override
    public Optional<CourseDto> findById(int id, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseDto.class,
                QUERIES.getProperty("course.findById"), conn, id).stream().findFirst();
    }

    @Override
    public boolean lockCourse(int id, Connection conn) throws PersistenceException {
        return lockResource("course.lockCourse", id, conn);
    }

    @Override
    public List<CourseCapacityDto> findOverlapping(int facilityId, LocalDate startDate, LocalDate endDate,
                                                  LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseCapacityDto.class,
                QUERIES.getProperty("course.findOverlapping"), conn,
                facilityId, endDate, startDate, endTime, startTime);
    }

    @Override
    public List<CourseCapacityDto> findTrainerOverlapping(int trainerId, LocalDate startDate, LocalDate endDate,
                                                         LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseCapacityDto.class,
                QUERIES.getProperty("course.findTrainerOverlapping"), conn,
                trainerId, endDate, startDate, endTime, startTime);
    }

    @Override
    public List<CourseDto> findByTrainerId(int trainerId, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseDto.class,
                QUERIES.getProperty("course.findByTrainerId"), conn, trainerId);
    }

    @Override
    public boolean lockFacility(int facilityId, Connection conn) throws PersistenceException {
        return lockResource("course.lockFacility", facilityId, conn);
    }

    @Override
    public boolean lockTrainer(int trainerId, Connection conn) throws PersistenceException {
        return lockResource("course.lockTrainer", trainerId, conn);
    }

    private boolean lockResource(String queryName, int id, Connection conn) throws PersistenceException {
        try {
            return new QueryRunner().query(conn, QUERIES.getProperty(queryName),
                    new ScalarHandler<Integer>(), id) != null;
        } catch (SQLException exception) {
            throw new PersistenceException(exception);
        }
    }

    @Override
    public int insert(CourseDto course, Connection conn) throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("course.insert"), conn,
                course.name(), course.sport(), course.description(), course.startDate(), course.endDate(),
                course.startTime(), course.endTime(), course.maxPlaces(), course.trainerId(), course.facilityId(),
                course.monday(), course.tuesday(), course.wednesday(), course.thursday(),
                course.friday(), course.saturday());
    }

    @Override
    public List<CourseSummaryDto> findAll(Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseSummaryDto.class,
                QUERIES.getProperty("course.findAll"), conn);
    }

    @Override
    public List<CourseDto> findByFacilityOn(int facilityId, LocalDate date, Connection conn) throws PersistenceException {
        String query = QUERIES.getProperty("course.findByFacilityOn");
        return AppDatabase.executeQueryPojo(
                CourseDto.class,
                query,
                conn,
                facilityId,
                date,
                date,
                date
        );
    }

    @Override
    public List<CourseDto> findByFacilityInDates(int facilityId, LocalDate start, LocalDate end, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseDto.class, QUERIES.getProperty("course.findByFacilityInDates"),
                conn, facilityId, end, start);
    }

    @Override
    public boolean isSessionCancelled(int courseId, LocalDate date, Connection conn) throws PersistenceException {
        try {
            Number count = new QueryRunner().query(conn, QUERIES.getProperty("course.isSessionCancelled"),
                    new ScalarHandler<Number>(), courseId, Date.valueOf(date));
            return count.longValue() > 0;
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }
    }

    @Override
    public void cancelSession(int courseId, LocalDate date, int repairOrderId, Connection conn)
            throws PersistenceException {
        AppDatabase.executeUpdate(QUERIES.getProperty("course.cancelSession"), conn,
                courseId, Date.valueOf(date), repairOrderId, courseId, Date.valueOf(date));
    }

    @Override
    public List<CourseDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) throws PersistenceException {
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);
        String query = QUERIES.getProperty("course.findInTimeInterval");
        return AppDatabase.executeQueryPojo(
                CourseDto.class,
                query,
                conn,
                endTime,    // VERY IMPORTANT: we MUST pass endTime first
                startTime   // and startTime last for the query to work
        );
    }

}
