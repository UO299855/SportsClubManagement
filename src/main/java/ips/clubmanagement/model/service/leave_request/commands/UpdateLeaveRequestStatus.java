package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.EmployeeGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;

import java.sql.Connection;
import java.sql.SQLException;

public class UpdateLeaveRequestStatus {

    private final int requestId;
    private final LeaveStatus status;

    public UpdateLeaveRequestStatus(int requestId, LeaveStatus status) {
        this.requestId = requestId;
        this.status = status;
    }

    public void execute() {
        validateInput();

        LeaveRequestGateway requests =
                Factories.persistence.createLeaveRequestGateway();

        EmployeeGateway employees =
                Factories.persistence.createEmployeeGateway();

        try (Connection conn = new AppDatabase().getConnection()) {
            LeaveRequestDto request = requests.findById(requestId, conn)
                    .orElseThrow(() -> new BusinessException(
                            "No existe la solicitud indicada"));

            if (!LeaveStatus.PENDING.name().equals(request.status())) {
                throw new BusinessException(
                        "Solo se pueden modificar solicitudes pendientes");
            }

            EmployeeGateway.EmployeeDto employee =
                    employees.findById(request.employeeId(), conn)
                            .orElseThrow(() -> new BusinessException(
                                    "No se ha encontrado el empleado"));

            boolean updated = requests.updateStatus(
                    requestId, status.name(), conn);

            if (!updated) {
                throw new BusinessException(
                        "No se ha podido actualizar la solicitud");
            }

            if (status == LeaveStatus.APPROVED
                    && employee.teamId() != null) {
                new RevalidateTeamLeaveRequests(
                        employee.teamId()).execute(conn);
            }

        } catch (SQLException e) {
            throw new BusinessException(
                    "Error al acceder a la base de datos "
                            + "al actualizar la solicitud de ausencia");
        }
    }

    private void validateInput() {
        if (requestId <= 0) {
            throw new BusinessException(
                    "El identificador de la solicitud no es válido");
        }

        if (status == null) {
            throw new BusinessException(
                    "El estado de la solicitud es obligatorio");
        }

        if (status == LeaveStatus.PENDING) {
            throw new BusinessException(
                    "No se puede cambiar una solicitud a pendiente");
        }
    }
}