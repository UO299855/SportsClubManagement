package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.creation.CourseCreator;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.FacilityCreator;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

public class FindCourses implements Command<List<Course>> {

    @Override
    public List<Course> execute(Connection conn) {
        CourseGateway gateway = Factories.persistence.createCourseGateway();
        List<Course> courses = new ArrayList<>();

        for (CourseSummaryDto summary : gateway.findAll(conn)) {
            CourseDto dto = gateway.findById(summary.id(), conn).orElseThrow();
            // Delegamos la instanciación al Creator
            courses.add(CourseCreator.fromDto(summary.id(), dto, conn));
        }

        return courses;
    }
}
