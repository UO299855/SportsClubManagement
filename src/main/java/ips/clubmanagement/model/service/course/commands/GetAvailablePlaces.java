package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseCapacityDto;
import ips.clubmanagement.db.tdg.facility.FacilityGateway.FacilityDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.ClubOpeningHours;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class GetAvailablePlaces implements Command<Integer> {

    private final Course course;

    public GetAvailablePlaces(Course course) {
        this.course = course;
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        validateSchedule();
        FacilityDto facility = Factories.persistence.createFacilityGateway()
                .findById(course.getFacility().getId(), conn)
                .orElseThrow(() -> new BusinessException("La instalación seleccionada no existe."));
        List<CourseCapacityDto> overlapping = Factories.persistence.createCourseGateway().findOverlapping(
                facility.id(), course.getStartDate(), course.getEndDate(),
                course.getStartTime(), course.getEndTime(), conn);

        long peak = 0;
        boolean hasSession = false;
        for (LocalDate date = course.getStartDate(); !date.isAfter(course.getEndDate()); date = date.plusDays(1)) {
            if (!course.getDaysOfWeek().contains(date.getDayOfWeek())) continue;
            hasSession = true;
            Map<LocalTime, Long> events = new TreeMap<>();
            for (CourseCapacityDto other : overlapping) {
                if (date.isBefore(other.startDate()) || date.isAfter(other.endDate())
                        || !runsOn(other, date.getDayOfWeek())) continue;
                LocalTime start = other.startTime().isBefore(course.getStartTime())
                        ? course.getStartTime() : other.startTime();
                LocalTime end = other.endTime().isAfter(course.getEndTime())
                        ? course.getEndTime() : other.endTime();
                events.merge(start, (long) other.maxPlaces(), Long::sum);
                events.merge(end, -(long) other.maxPlaces(), Long::sum);
            }
            long occupied = 0;
            for (long change : events.values()) {
                occupied += change;
                peak = Math.max(peak, occupied);
            }
        }
        if (!hasSession) {
            throw new BusinessException("No hay ningún día seleccionado dentro de las fechas del cursillo.");
        }
        return (int) Math.max(0, facility.capacity() - peak);
    }

    private void validateSchedule() {
        if (course == null || course.getFacility() == null || course.getFacility().getId() == null
                || course.getStartDate() == null || course.getEndDate() == null
                || course.getStartTime() == null || course.getEndTime() == null
                || course.getDaysOfWeek() == null || course.getDaysOfWeek().isEmpty()
                || course.getDaysOfWeek().contains(DayOfWeek.SUNDAY)) {
            throw new BusinessException("Selecciona una instalación, fechas, días y horas válidos.");
        }
        if (course.getStartDate().isAfter(course.getEndDate())) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        if (!course.getStartTime().isBefore(course.getEndTime())) {
            throw new BusinessException("La hora de fin debe ser posterior a la hora de inicio.");
        }
        if (course.getStartTime().isBefore(ClubOpeningHours.OPENING_TIME)
                || course.getEndTime().isAfter(ClubOpeningHours.CLOSING_TIME)) {
            throw new BusinessException("El horario del cursillo debe estar entre las "
                    + ClubOpeningHours.OPENING_TIME + " y las " + ClubOpeningHours.CLOSING_TIME + ".");
        }
    }

    private boolean runsOn(CourseCapacityDto other, DayOfWeek day) {
        return switch (day) {
            case MONDAY -> other.monday();
            case TUESDAY -> other.tuesday();
            case WEDNESDAY -> other.wednesday();
            case THURSDAY -> other.thursday();
            case FRIDAY -> other.friday();
            case SATURDAY -> other.saturday();
            case SUNDAY -> false;
        };
    }
}
