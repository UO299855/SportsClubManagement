package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class FindLeaveRequestsByEmployee {

    private final int employeeId;

    public FindLeaveRequestsByEmployee(int employeeId) {
        this.employeeId = employeeId;
    }

    public List<LeaveRequestDto> execute() {
        if (employeeId <= 0) {
            throw new BusinessException(
                    "El identificador del empleado no es válido"
            );
        }

        LeaveRequestGateway requests =
                Factories.persistence.createLeaveRequestGateway();

        try (Connection conn = new AppDatabase().getConnection()) {
            return requests.findByEmployeeId(employeeId, conn);

        } catch (SQLException | PersistenceException e) {
            throw new BusinessException(
                    "Error al acceder a la base de datos al consultar "
                            + "las solicitudes de ausencia"
            );
        }
    }
}