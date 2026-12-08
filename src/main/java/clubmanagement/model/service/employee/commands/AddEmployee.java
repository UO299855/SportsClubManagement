package clubmanagement.model.service.employee.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.app_user.AppUserGateway.AppUserDto;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.db.tdg.schedule.ScheduleGateway;
import clubmanagement.db.tdg.schedule.ScheduleGateway.ScheduleDto;
import clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.auth.PasswordHasher;
import clubmanagement.model.service.command.Command;
import clubmanagement.model.service.employee.validators.EmployeeValidator;

import java.sql.Connection;
import java.time.DayOfWeek;

public class AddEmployee implements Command<Void> {

    private final Employee employee;
    private final Schedule schedule;
    private final String username;
    private final String password;

    public AddEmployee(Employee employee, Schedule schedule) {
        this(employee, schedule, null, null);
    }

    public AddEmployee(Employee employee, Schedule schedule, String username, String password) {
        this.employee = employee;
        this.schedule = schedule;
        this.username = username;
        this.password = password;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        validateEmployee(employee, schedule);

        EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
        EmployeeValidator.validateUniqueDataManager(employee, employeeGateway, conn);
        ScheduleGateway scheduleGateway = Factories.persistence.createScheduleGateway();
        EmployeeDto dto = new EmployeeDtoBuilder()
                .withName(employee.getName().trim())
                .withRole(employee.getRole().name())
                .withIsActive(employee.isActive())
                .withVacationDays(employee.getVacationDays())
                .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                .build();
        int employeeId = employeeGateway.insert(dto, conn);

        ScheduleDto scheduleDto = new ScheduleDto(null, employeeId,
                schedule.getStartDate(), schedule.getEndDate(), schedule.getShiftType().name(),
                schedule.getStartTime(DayOfWeek.MONDAY), schedule.getStartTime(DayOfWeek.TUESDAY),
                schedule.getStartTime(DayOfWeek.WEDNESDAY), schedule.getStartTime(DayOfWeek.THURSDAY),
                schedule.getStartTime(DayOfWeek.FRIDAY), schedule.getStartTime(DayOfWeek.SATURDAY),
                schedule.getStartTime(DayOfWeek.SUNDAY));
        scheduleGateway.insert(scheduleDto, conn);
        insertCredentials(conn, employeeId);
        return null;
    }

    private void insertCredentials(Connection conn, int employeeId) throws PersistenceException {
        if (username == null && password == null) {
            return;
        }
        Credentials.validateUsername(username);
        Credentials.validatePassword(password);
        String normalized = Credentials.normalizeUsername(username);
        AppUserGateway gateway = Factories.persistence.createAppUserGateway();
        if (gateway.findByUsername(normalized, conn).isPresent()) {
            throw new BusinessException("Ese nombre de usuario ya está en uso.");
        }
        gateway.insert(new AppUserDto(null, normalized, PasswordHasher.hash(password),
                employeeId, null), conn);
    }

    private void validateEmployee(Employee employee, Schedule schedule) {
        EmployeeValidator.validatePersonalData(employee);
        if (employee.getId() != null) {
            throw new BusinessException("El empleado ya tiene un identificador; no se puede dar de alta de nuevo.");
        }

        EmployeeValidator.validateSchedule(schedule);
        if (schedule.getId() != null) {
            throw new BusinessException("La jornada debe ser nueva.");
        }
    }
}
