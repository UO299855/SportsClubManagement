package ips.clubmanagement.model.service.employee.validators;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class TrainerCoursesValidator {

    public static void lockEmployee(int employeeId, Connection conn) throws PersistenceException {
        if (!Factories.persistence.createCourseGateway().lockTrainer(employeeId, conn)) {
            throw new BusinessException("El empleado no existe.");
        }
    }

    public static void validateNoCourses(int employeeId, String action, Connection conn)
            throws PersistenceException {
        if (!Factories.persistence.createCourseGateway().findByTrainerId(employeeId, conn).isEmpty()) {
            throw new BusinessException("No se puede " + action + " porque tiene cursillos asignados.");
        }
    }

    public static void validateSchedule(int employeeId, Connection conn) throws PersistenceException {
        List<CourseDto> courses = Factories.persistence.createCourseGateway().findByTrainerId(employeeId, conn);
        if (courses.isEmpty()) return;
        List<Schedule> schedules = Factories.persistence.createScheduleGateway().findByEmployeeId(employeeId, conn)
                .stream().map(dto -> ScheduleCreator.createSchedule(dto, null)).toList();
        for (CourseDto course : courses) {
            for (LocalDate date = course.startDate(); !date.isAfter(course.endDate()); date = date.plusDays(1)) {
                if (!hasSession(course, date.getDayOfWeek())) continue;
                LocalDate sessionDate = date;
                if (schedules.stream().noneMatch(schedule -> covers(schedule, course, sessionDate))) {
                    throw new BusinessException("No se puede modificar la jornada: el cursillo "
                            + course.name() + " quedaría fuera de ella el día " + date + ".");
                }
            }
        }
    }

    private static boolean covers(Schedule schedule, CourseDto course, LocalDate date) {
        if (date.isBefore(schedule.getStartDate()) || date.isAfter(schedule.getEndDate())) return false;
        LocalTime start = schedule.getStartTime(date.getDayOfWeek());
        return start != null && !course.startTime().isBefore(start)
                && !course.endTime().isAfter(start.plusHours(schedule.getShiftType().durationHours));
    }

    private static boolean hasSession(CourseDto course, DayOfWeek day) {
        return Boolean.TRUE.equals(switch (day) {
            case MONDAY -> course.monday();
            case TUESDAY -> course.tuesday();
            case WEDNESDAY -> course.wednesday();
            case THURSDAY -> course.thursday();
            case FRIDAY -> course.friday();
            case SATURDAY -> course.saturday();
            case SUNDAY -> false;
        });
    }
}
