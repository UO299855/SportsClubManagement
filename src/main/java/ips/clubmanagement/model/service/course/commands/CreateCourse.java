package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseCapacityDto;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.InsufficientCourseCapacityException;

import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.rental.commands.CancelRentalsForFacilityPeriod;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationReason;
import ips.clubmanagement.model.service.reservation.impl.commands.ForceCancelReservations;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public class CreateCourse implements Command<Void> {
    private final Course course;

    public CreateCourse(Course course) {
        this.course = course;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException, BusinessException {
        validateCourse();
        CourseGateway gateway = Factories.persistence.createCourseGateway();
        if (!gateway.lockFacility(course.getFacility().getId(), conn)) {
            throw new BusinessException("La instalación seleccionada no existe.");
        }
        if (!gateway.lockTrainer(course.getTrainer().getId(), conn)) {
            throw new BusinessException("El entrenador seleccionado no existe.");
        }
        EmployeeDto trainer = Factories.persistence.createEmployeeGateway()
                .findById(course.getTrainer().getId(), conn)
                .orElseThrow(() -> new BusinessException("El entrenador seleccionado no existe."));
        if (!Boolean.TRUE.equals(trainer.isActive()) || !Role.TRAINER.name().equals(trainer.role())) {
            throw new BusinessException("El empleado seleccionado debe ser un entrenador activo.");
        }

        int available = new GetAvailablePlaces(course).execute(conn);
        for (LocalDate date = course.getStartDate(); !date.isAfter(course.getEndDate()); date = date.plusDays(1)) {
            if (course.getDaysOfWeek().contains(date.getDayOfWeek())
                    && Factories.persistence.createRepairOrderGateway().hasOverlappingForFacility(
                            course.getFacility().getId(), date.atTime(course.getStartTime()),
                            date.atTime(course.getEndTime()), conn)) {
                throw new BusinessException("La instalación está cerrada por una reparación el día " + date + ".");
            }
        }
        if (course.getMaxPlaces() > available) {
            throw new InsufficientCourseCapacityException(course.getMaxPlaces(), available);
        }
        validateTrainerAvailability(conn);
        List<CourseCapacityDto> overlapping = gateway.findTrainerOverlapping(trainer.id(), course.getStartDate(),
                course.getEndDate(), course.getStartTime(), course.getEndTime(), conn);
        for (CourseCapacityDto other : overlapping) {
            if (sharesSession(other, conn)) {
                throw new BusinessException("El entrenador ya tiene otro cursillo en ese horario.");
            }
        }

        Set<DayOfWeek> days = course.getDaysOfWeek();
        int courseId = gateway.insert(new CourseDto(course.getId(),
                course.getName().trim(), course.getSport().trim(), course.getDescription(),
                course.getStartDate(), course.getEndDate(), course.getStartTime(), course.getEndTime(),
                course.getMaxPlaces(), trainer.id(), course.getFacility().getId(),
                days.contains(DayOfWeek.MONDAY), days.contains(DayOfWeek.TUESDAY),
                days.contains(DayOfWeek.WEDNESDAY), days.contains(DayOfWeek.THURSDAY),
                days.contains(DayOfWeek.FRIDAY), days.contains(DayOfWeek.SATURDAY)), conn);
        for (LocalDate date = course.getStartDate(); !date.isAfter(course.getEndDate()); date = date.plusDays(1)) {
            if (days.contains(date.getDayOfWeek())) {
                new ForceCancelReservations(course.getFacility().getId(), date.atTime(course.getStartTime()),
                        date.atTime(course.getEndTime()), ForcedCancellationReason.COURSE).execute(conn);
                new CancelRentalsForFacilityPeriod(course.getFacility().getId(),
                        date.atStartOfDay(), date.plusDays(1).atStartOfDay(),
                        RentalCancellationReason.CURSO, courseId).execute(conn);
            }
        }
        return null;
    }

    private void validateCourse() {
        if (course == null || course.getName() == null || course.getName().isBlank()) {
            throw new BusinessException("El nombre del cursillo es obligatorio.");
        }
        if (course.getName().trim().length() > 100) {
            throw new BusinessException("El nombre del cursillo no puede superar los 100 caracteres.");
        }
        if (course.getSport() == null || course.getSport().isBlank()) {
            throw new BusinessException("El deporte del cursillo es obligatorio.");
        }
        if (course.getSport().trim().length() > 100) {
            throw new BusinessException("El deporte no puede superar los 100 caracteres.");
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

    private void validateTrainerAvailability(Connection conn) throws PersistenceException {
        int trainerId = course.getTrainer().getId();
        List<Schedule> schedules = Factories.persistence.createScheduleGateway()
                .findByEmployeeId(trainerId, conn).stream()
                .map(dto -> ScheduleCreator.createSchedule(dto, null)).toList();
        List<LeaveRequestDto> leaveRequests = Factories.persistence.createLeaveRequestGateway()
                .findOverlappingByEmployeeId(trainerId, course.getStartDate(), course.getEndDate(), conn);

        for (LocalDate date = course.getStartDate(); !date.isAfter(course.getEndDate()); date = date.plusDays(1)) {
            if (!course.getDaysOfWeek().contains(date.getDayOfWeek())) continue;
            LocalDate sessionDate = date;
            boolean withinSchedule = schedules.stream().anyMatch(schedule -> {
                if (sessionDate.isBefore(schedule.getStartDate()) || sessionDate.isAfter(schedule.getEndDate())) {
                    return false;
                }
                LocalTime start = schedule.getStartTimes().get(sessionDate.getDayOfWeek());
                return start != null && !course.getStartTime().isBefore(start)
                        && !course.getEndTime().isAfter(start.plusHours(schedule.getShiftType().durationHours));
            });
            if (!withinSchedule) {
                throw new BusinessException("El horario del cursillo está fuera de la jornada del entrenador el día "
                        + date + ".");
            }
            boolean onLeave = leaveRequests.stream().anyMatch(request ->
                    LeaveStatus.APPROVED.name().equals(request.status())
                            && !sessionDate.isBefore(request.startDate()) && !sessionDate.isAfter(request.endDate()));
            if (onLeave) {
                throw new BusinessException("El entrenador tiene vacaciones o un permiso aprobado el día " + date + ".");
            }
        }
    }

    private boolean sharesSession(CourseCapacityDto other, Connection conn) {
        LocalDate start = course.getStartDate().isAfter(other.startDate())
                ? course.getStartDate() : other.startDate();
        LocalDate end = course.getEndDate().isBefore(other.endDate())
                ? course.getEndDate() : other.endDate();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            DayOfWeek day = date.getDayOfWeek();
            if (!course.getDaysOfWeek().contains(day)) continue;
            if (other.runsOn(day)
                    && !Factories.persistence.createCourseGateway().isSessionCancelled(other.id(), date, conn)) return true;
        }
        return false;
    }
}
