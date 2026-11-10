package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.util.EnumSet;

public final class CourseCreator {

    private CourseCreator() {
        // Clase de utilidad
    }


    public static Course fromDto(CourseGateway.CourseDto dto, Connection conn) {
        return fromDto(dto.id(), dto, conn);
    }

    public static Course fromDto(Integer id, CourseGateway.CourseDto dto, Connection conn) {
        Course course = new Course();
        course.setId(id);
        course.setName(dto.name());
        course.setSport(dto.sport());
        course.setDescription(dto.description());
        course.setStartDate(dto.startDate());
        course.setEndDate(dto.endDate());
        course.setStartTime(dto.startTime());
        course.setEndTime(dto.endTime());
        course.setMaxPlaces(dto.maxPlaces());

        // Mapeo de días de la semana
        boolean[] days = {dto.monday(), dto.tuesday(), dto.wednesday(),
                dto.thursday(), dto.friday(), dto.saturday()};
        EnumSet<DayOfWeek> selectedDays = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < days.length; i++) {
            if (days[i]) selectedDays.add(DayOfWeek.of(i + 1));
        }
        course.setDaysOfWeek(selectedDays);

        // Fetching y creación de dependencias (Trainer y Facility)
        course.setTrainer(EmployeeCreator.createEmployee(
                Factories.persistence.createEmployeeGateway()
                        .findById(dto.trainerId(), conn).orElseThrow()
        ));

        course.setFacility(FacilityCreator.createFacility(
                Factories.persistence.createFacilityGateway()
                        .findById(dto.facilityId(), conn).orElseThrow()
        ));

        return course;
    }
}
