package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class CreateLeaveRequest {

    private final int employeeId;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final LeaveType type;

    public CreateLeaveRequest(int employeeId, LocalDate startDate,
                              LocalDate endDate, LeaveType type) {
        this.employeeId = employeeId;
        this.startDate = startDate;
        this.endDate = endDate;
        this.type = type;
    }

    public int execute() {
        validateInput();

        EmployeeGateway employees =
                Factories.persistence.createEmployeeGateway();

        LeaveRequestGateway requests =
                Factories.persistence.createLeaveRequestGateway();

        try (Connection conn = new AppDatabase().getConnection()) {
            if (!employees.existsActive(employeeId, conn)) {
                throw new BusinessException(
                        "El empleado no existe o está inactivo");
            }

            EmployeeGateway.EmployeeDto employee = employees.findById(
                    employeeId, conn
            ).orElseThrow(() -> new BusinessException(
                    "No se ha encontrado el empleado"));

            if (employee.teamId() == null) {
                throw new BusinessException(
                        "El empleado no pertenece a ningún equipo");
            }

            List<LeaveRequestDto> overlappingRequests =
                    requests.findOverlappingByEmployeeId(
                            employeeId, startDate, endDate, conn);

            if (!overlappingRequests.isEmpty()) {
                throw new BusinessException(
                        "Ya existe una solicitud pendiente o aprobada "
                                + "que se solapa con estas fechas");
            }

            LeaveRequestRules.validateAnnualBalance(
                    employeeId, startDate, endDate, type, conn);

            LeaveRequestRules.validateTeamCoverage(
                    employeeId, employee.teamId(),
                    startDate, endDate, conn);

            LeaveRequestDto request = new LeaveRequestDto(
                    null,
                    employeeId,
                    startDate,
                    endDate,
                    type.name(),
                    LeaveStatus.PENDING.name()
            );

            return requests.insert(request, conn);

        } catch (SQLException | PersistenceException e) {
            throw new BusinessException(
                    "Error al acceder a la base de datos al crear la solicitud de ausencia");
        }
    }

    private void validateInput() {
        if (employeeId <= 0) {
            throw new BusinessException(
                    "El identificador del empleado no es válido");
        }

        if (startDate == null || endDate == null) {
            throw new BusinessException(
                    "Las fechas de inicio y fin son obligatorias");
        }

        if (endDate.isBefore(startDate)) {
            throw new BusinessException(
                    "La fecha de fin no puede ser anterior "
                            + "a la fecha de inicio");
        }

        if (type == null) {
            throw new BusinessException(
                    "El tipo de solicitud es obligatorio");
        }
    }
}
