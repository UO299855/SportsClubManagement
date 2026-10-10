package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.db.tdg.builder.EmployeeDtoBuilder;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.EmployeeService;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

public class EmployeeServiceImpl implements EmployeeService {

    @Override
    public List<Employee> findAllEmployees() {
        try(Connection conn = new AppDatabase().getConnection()) {
            List<EmployeeDto> employeeDtos = GatewayFactoryImpl
                    .getInstance()
                    .createEmployeeGateway()
                    .findAll(conn);
            return employeeDtos.stream().map(EmployeeCreator::createEmployee).toList();
        } catch(PersistenceException e) {
            throw new BusinessException(e);
        } catch(SQLException e) {
            throw new AppDbSetupException(e);
        }
    }

    @Override
    public void addEmployee(Employee employee, Schedule schedule) {
        validateEmployee(employee, schedule);

        try (Connection conn = new AppDatabase().getConnection()) {
            conn.setAutoCommit(false);
            int employeeId;
            int scheduleId;
            try {
                EmployeeDto dto = new EmployeeDtoBuilder()
                        .withName(employee.getName().trim())
                        .withRole(employee.getRole().name())
                        .withIsActive(employee.isActive())
                        .withVacationDays(employee.getVacationDays())
                        .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                        .withTeamId(employee.getTeam() == null ? null : employee.getTeam().getId())
                        .build();
                employeeId = GatewayFactoryImpl.getInstance()
                        .createEmployeeGateway().insert(dto, conn);

                ScheduleDto scheduleDto = new ScheduleDto(null, employeeId,
                        schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                        schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                        schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                        schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                        schedule.getStartTime(DayOfWeek.SUNDAY));
                scheduleId = GatewayFactoryImpl.getInstance()
                        .createScheduleGateway().insert(scheduleDto, conn);

                conn.commit();

            } catch (PersistenceException | SQLException | RuntimeException e) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackError) {
                    e.addSuppressed(rollbackError);
                }
                throw e;
            }
            employee.setId(employeeId);
            schedule.setId(scheduleId);
            schedule.setEmployee(employee);
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }

    private void validateEmployee(Employee employee, Schedule schedule) {
        if (employee == null || employee.getName() == null || employee.getName().isBlank()) {
            throw new BusinessException("Debes introducir el nombre del empleado.");
        }
        if (employee.getId() != null) {
            throw new BusinessException("El empleado ya tiene un identificador; no se puede dar de alta de nuevo.");
        }
        if (employee.getRole() == null) {
            throw new BusinessException("Debes seleccionar el rol del empleado.");
        }
        if (employee.getVacationDays() < 0 || employee.getPersonalLeaveDays() < 0) {
            throw new BusinessException("Los días de vacaciones y asuntos propios no pueden ser negativos.");
        }
        if (employee.getTeam() != null && employee.getTeam().getId() == null) {
            throw new BusinessException("El equipo seleccionado debe existir.");
        }
        if (schedule == null || schedule.getShiftType() == null) {
            throw new BusinessException("Debes proporcionar una jornada y su tipo.");
        }
        if (schedule.getId() != null) {
            throw new BusinessException("La jornada debe ser nueva.");
        }
        if (schedule.getStartDate() == null || schedule.getEndDate() == null) {
            throw new BusinessException("Debes proporcionar las fechas de vigencia de la jornada.");
        }
        if (schedule.getEndDate().isBefore(schedule.getStartDate())) {
            throw new BusinessException("La fecha de fin no puede ser anterior a la fecha de inicio.");
        }
        int hours = schedule.getShiftType() == ShiftType.FULL_TIME ? 8 : 4;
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
        }
    }

    @Override
    public Optional<Schedule> scheduleForEmployee(Employee employee, Date dateOfWork) {
        return Optional.empty();
    }

    @Override
    public Map<Team, List<Employee>> getEmployeesByTeam() {
        try (Connection conn = new AppDatabase().getConnection()) {
            List<EmployeeDto> employeeDtos = GatewayFactoryImpl
                    .getInstance()
                    .createEmployeeGateway()
                    .findAll(conn);

            // Create a single Team per id
            Map<Integer, Team> teamInstances = employeeDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .collect(Collectors.toMap(
                            EmployeeDto::teamId,
                            dto -> new TeamBuilder()
                                    .withId(dto.teamId())
                                    .withName(dto.teamName())
                                    .build(),
                            (existing, replacement) -> existing // Avoids key duplicates
                    ));

            // Map all dtos to the same team
            return employeeDtos.stream()
                    .filter(dto -> dto.teamId() != null) // Exclude employees that are not on any teams
                    .map(dto -> EmployeeCreator.createEmployee(dto, teamInstances.get(dto.teamId())))
                    .collect(Collectors.groupingBy(Employee::getTeam));

        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}
