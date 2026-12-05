package clubmanagement.model.service.employee.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Role;
import clubmanagement.model.service.command.Command;
import clubmanagement.model.service.employee.validators.EmployeeValidator;
import clubmanagement.model.service.employee.validators.TrainerCoursesValidator;

import java.sql.Connection;

public class ModifyEmployee implements Command<Void> {
    private final Employee employee;

    public ModifyEmployee(Employee employee) {
        this.employee = employee;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (employee == null || employee.getId() == null || employee.getId() <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        EmployeeValidator.validatePersonalData(employee);
        EmployeeGateway employees = Factories.persistence.createEmployeeGateway();
        TrainerCoursesValidator.lockEmployee(employee.getId(), conn);
        EmployeeDto storedEmployee = employees.findById(employee.getId(), conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        EmployeeValidator.validateNonAdminRole(storedEmployee.role());
        EmployeeValidator.validateUniqueDataManager(employee, employees, conn);
        if (!storedEmployee.role().equals(employee.getRole().name())) {
            TrainerCoursesValidator.validateNoCourses(employee.getId(), "cambiar el rol del empleado", conn);
        }
        if (employee.getRole() == Role.TRAINER && storedEmployee.teamId() != null) {
            throw new BusinessException("No se puede cambiar el rol a entrenador mientras el empleado pertenezca a un equipo.");
        }
        // El estado y el equipo se conservan: esta operación no los modifica.
        EmployeeDto updatedEmployee = new EmployeeDtoBuilder(storedEmployee)
                .withName(employee.getName().trim())
                .withRole(employee.getRole().name())
                .withVacationDays(employee.getVacationDays())
                .withPersonalLeaveDays(employee.getPersonalLeaveDays())
                .build();
        if (!employees.update(updatedEmployee, conn)) {
            throw new BusinessException("No se ha podido actualizar el empleado.");
        }
        return null;
    }
}
