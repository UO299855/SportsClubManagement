package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.model.entity.Course;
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
            Course course = new Course();
            course.setId(summary.id());
            course.setName(dto.name());
            course.setSport(dto.sport());
            course.setDescription(dto.description());
            course.setStartDate(dto.startDate());
            course.setEndDate(dto.endDate());
            course.setStartTime(dto.startTime());
            course.setEndTime(dto.endTime());
            course.setMaxPlaces(dto.maxPlaces());
            boolean[] days = {dto.monday(), dto.tuesday(), dto.wednesday(),
                    dto.thursday(), dto.friday(), dto.saturday()};
            EnumSet<DayOfWeek> selectedDays = EnumSet.noneOf(DayOfWeek.class);
            for (int i = 0; i < days.length; i++) {
                if (days[i]) selectedDays.add(DayOfWeek.of(i + 1));
            }
            course.setDaysOfWeek(selectedDays);
            course.setTrainer(EmployeeCreator.createEmployee(Factories.persistence.createEmployeeGateway()
                    .findById(dto.trainerId(), conn).orElseThrow()));
            course.setFacility(FacilityCreator.createFacility(Factories.persistence.createFacilityGateway()
                    .findById(dto.facilityId(), conn).orElseThrow()));
            courses.add(course);
        }
        return courses;
    }
}
