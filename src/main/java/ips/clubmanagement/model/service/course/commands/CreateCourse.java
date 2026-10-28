package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseCapacityDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.InsufficientCourseCapacityException;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;

public class CreateCourse implements Command<Void> {
    private final Course course;

    public CreateCourse(Course course) {
        this.course = course;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException, BusinessException {
        validateCourse();
        var gateway = Factories.persistence.createCourseGateway();
        if (!gateway.lockFacility(course.getFacility().getId(), conn)) {
            throw new BusinessException("La instalación seleccionada no existe.");
        }
        if (!gateway.lockTrainer(course.getTrainer().getId(), conn)) {
            throw new BusinessException("El entrenador seleccionado no existe.");
        }
        var trainer = Factories.persistence.createEmployeeGateway()
                .findById(course.getTrainer().getId(), conn)
                .orElseThrow(() -> new BusinessException("El entrenador seleccionado no existe."));
        if (!Boolean.TRUE.equals(trainer.isActive()) || !Role.TRAINER.name().equals(trainer.role())) {
            throw new BusinessException("El empleado seleccionado debe ser un entrenador activo.");
        }

        int available = new GetAvailablePlaces(course).execute(conn);
        if (course.getMaxPlaces() > available) {
            throw new InsufficientCourseCapacityException(course.getMaxPlaces(), available);
        }
        var overlapping = gateway.findTrainerOverlapping(trainer.id(), course.getStartDate(),
                course.getEndDate(), course.getStartTime(), course.getEndTime(), conn);
        for (CourseCapacityDto other : overlapping) {
            if (sharesSession(other)) {
                throw new BusinessException("El entrenador ya tiene otro cursillo en ese horario.");
            }
        }

        var days = course.getDaysOfWeek();
        gateway.insert(new CourseDto(course.getName().trim(), course.getDescription(),
                course.getStartDate(), course.getEndDate(), course.getStartTime(), course.getEndTime(),
                course.getMaxPlaces(), trainer.id(), course.getFacility().getId(),
                days.contains(DayOfWeek.MONDAY), days.contains(DayOfWeek.TUESDAY),
                days.contains(DayOfWeek.WEDNESDAY), days.contains(DayOfWeek.THURSDAY),
                days.contains(DayOfWeek.FRIDAY), days.contains(DayOfWeek.SATURDAY)), conn);
        return null;
    }

    private void validateCourse() {
        if (course == null || course.getName() == null || course.getName().isBlank()) {
            throw new BusinessException("El nombre del cursillo es obligatorio.");
        }
        if (course.getName().trim().length() > 100) {
            throw new BusinessException("El nombre del cursillo no puede superar los 100 caracteres.");
        }
        if (course.getId() != null) {
            throw new BusinessException("El cursillo debe ser nuevo.");
        }
        if (course.getTrainer() == null || course.getTrainer().getId() == null) {
            throw new BusinessException("Selecciona un entrenador.");
        }
        if (course.getFacility() == null || course.getFacility().getId() == null) {
            throw new BusinessException("Selecciona una instalación.");
        }
        if (course.getMaxPlaces() <= 0) {
            throw new BusinessException("El número de plazas debe ser positivo.");
        }
    }

    private boolean sharesSession(CourseCapacityDto other) {
        LocalDate start = course.getStartDate().isAfter(other.startDate())
                ? course.getStartDate() : other.startDate();
        LocalDate end = course.getEndDate().isBefore(other.endDate())
                ? course.getEndDate() : other.endDate();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            DayOfWeek day = date.getDayOfWeek();
            if (!course.getDaysOfWeek().contains(day)) continue;
            boolean trainerHasSession = switch (day) {
                case MONDAY -> other.monday();
                case TUESDAY -> other.tuesday();
                case WEDNESDAY -> other.wednesday();
                case THURSDAY -> other.thursday();
                case FRIDAY -> other.friday();
                case SATURDAY -> other.saturday();
                case SUNDAY -> false;
            };
            if (trainerHasSession) return true;
        }
        return false;
    }
}
