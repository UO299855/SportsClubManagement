package ips.clubmanagement.model.service.employee.validators;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;

public class EmployeeValidator {

    public static void validateUniqueDataManager(Employee employee, EmployeeGateway employees, Connection conn)
            throws PersistenceException {
        if (employee.getRole() == Role.DATA_MANAGER && employees.findAll(conn).stream()
                .anyMatch(existing -> Role.DATA_MANAGER.name().equals(existing.role())
                        && !existing.id().equals(employee.getId()))) {
            throw new BusinessException("Ya existe un responsable de datos.");
        }
    }

    public static void validateNonAdminRole(String role) {
        if (Role.ADMIN.name().equals(role)) {
            throw new BusinessException("No se pueden crear, editar ni eliminar administradores.");
        }
    }

    public static void validatePersonalData(Employee employee) {
        if (employee == null || employee.getName() == null || employee.getName().isBlank()) {
            throw new BusinessException("Debes introducir el nombre del empleado.");
        }
        if (employee.getRole() == null) {
            throw new BusinessException("Debes seleccionar el rol del empleado.");
        }
        validateNonAdminRole(employee.getRole().name());
        if (employee.getVacationDays() < 0 || employee.getPersonalLeaveDays() < 0) {
            throw new BusinessException("Los días de vacaciones y asuntos propios no pueden ser negativos.");
        }
    }

    public static void validateSchedule(Schedule schedule) {
        if (schedule == null || schedule.getShiftType() == null) {
            throw new BusinessException("Debes proporcionar una jornada y su tipo.");
        }
        if (schedule.getStartDate() == null || schedule.getEndDate() == null) {
            throw new BusinessException("Debes proporcionar las fechas de vigencia de la jornada.");
        }
        if (schedule.getEndDate().isBefore(schedule.getStartDate())) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        if (schedule.getEndDate().isBefore(schedule.getStartDate().plusDays(Schedule.MIN_DURATION_DAYS - 1))) {
            throw new BusinessException("La jornada debe tener una vigencia mínima de una semana (7 días).");
        }
        int hours = schedule.getShiftType().durationHours;
        if (schedule.getStartTimes() == null || schedule.getStartTimes().size() != 5) {
            throw new BusinessException("Debes seleccionar exactamente 5 días de trabajo para cumplir "
                    + (hours * 5) + " horas semanales.");
        }
        for (Map.Entry<DayOfWeek, LocalTime> entry : schedule.getStartTimes().entrySet()) {
            LocalTime start = entry.getValue();
            if (entry.getKey() == null || entry.getKey() == DayOfWeek.SUNDAY) {
                throw new BusinessException("El club abre de lunes a sábado.");
            }
            if (start == null || start.isBefore(Schedule.OPENING_TIME)
                    || start.isAfter(Schedule.CLOSING_TIME.minusHours(hours))) {
                throw new BusinessException("El horario del " + entry.getKey()
                        + " debe estar entre las " + Schedule.OPENING_TIME + " y las " + Schedule.CLOSING_TIME
                        + " y durar exactamente " + hours + " horas seguidas.");
            }
            if (start.getMinute() != 0 || start.getSecond() != 0 || start.getNano() != 0) {
                throw new BusinessException("El horario del " + entry.getKey()
                        + " debe empezar a una hora en punto.");
            }
        }
    }
}
