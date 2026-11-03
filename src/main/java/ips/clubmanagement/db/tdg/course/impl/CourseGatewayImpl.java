package ips.clubmanagement.db.tdg.course.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.util.PropertiesUtil;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Properties;

public class CourseGatewayImpl implements CourseGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/course.properties");

    @Override
    public List<CourseCapacityDto> findOverlapping(int facilityId, LocalDate startDate, LocalDate endDate,
                                                  LocalTime startTime, LocalTime endTime, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseCapacityDto.class,
                QUERIES.getProperty("course.findOverlapping"), conn,
                facilityId, endDate, startDate, endTime, startTime);
    }

    @Override
    public List<CourseSummaryDto> findAll(Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(CourseSummaryDto.class,
                QUERIES.getProperty("course.findAll"), conn);
    }
}
