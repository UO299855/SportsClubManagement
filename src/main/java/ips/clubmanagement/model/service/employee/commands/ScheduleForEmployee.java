package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

public class ScheduleForEmployee {

    private final Employee employee;
    private final Date dateOfWork;

    public ScheduleForEmployee(Employee employee, Date dateOfWork) {
        this.employee = employee;
        this.dateOfWork = dateOfWork;
    }

    public Optional<Schedule> execute() {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        if (dateOfWork == null) {
            throw new BusinessException("Debes proporcionar la fecha de trabajo.");
        }
        LocalDate date = new java.sql.Date(dateOfWork.getTime()).toLocalDate(); //No queremos la hora, solo la fecha

        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        try (Connection conn = new AppDatabase().getConnection()) {
            List<ScheduleDto> schedules = scheduleGateway.findByEmployeeId(employee.getId(), conn);

            for (ScheduleDto dto : schedules) {
                boolean beforeStart = date.isBefore(dto.startDate());
                boolean afterEnd = date.isAfter(dto.endDate());

                if (!beforeStart && !afterEnd) {
                    Schedule schedule = ScheduleCreator.createSchedule(dto, employee);
                    return Optional.of(schedule);
                }
            }

            return Optional.empty();
        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}
