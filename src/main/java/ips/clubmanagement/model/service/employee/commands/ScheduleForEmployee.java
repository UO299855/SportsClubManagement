package ips.clubmanagement.model.service.employee.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Optional;

public class ScheduleForEmployee implements Command<Optional<Schedule>> {

    private final Employee employee;
    private final Date dateOfWork;

    public ScheduleForEmployee(Employee employee, Date dateOfWork) {
        this.employee = employee;
        this.dateOfWork = dateOfWork;
    }

    @Override
    public Optional<Schedule> execute(Connection conn) throws PersistenceException {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        if (dateOfWork == null) {
            throw new BusinessException("Debes proporcionar la fecha de trabajo.");
        }
        LocalDate date = new java.sql.Date(dateOfWork.getTime()).toLocalDate(); //No queremos la hora, solo la fecha

        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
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
    }
}
