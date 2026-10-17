package ips.clubmanagement.model.service.leave_request.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.LeaveRequestGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveStatus;

import java.sql.Connection;
import java.sql.SQLException;

public class UpdateLeaveRequestStatus {

    private final int requestId;
    private final LeaveStatus status;

    public UpdateLeaveRequestStatus(
            int requestId,
            LeaveStatus status
    ) {
        this.requestId = requestId;
        this.status = status;
    }

    public void execute() {
        if (requestId <= 0) {
            throw new BusinessException(
                    "El identificador de la solicitud no es válido"
            );
        }

        if (status == null) {
            throw new BusinessException(
                    "El estado de la solicitud es obligatorio"
            );
        }

        LeaveRequestGateway requests =
                Factories.persistence.createLeaveRequestGateway();

        try (Connection conn = new AppDatabase().getConnection()) {
            requests.findById(requestId, conn)
                    .orElseThrow(() -> new BusinessException(
                            "No existe la solicitud indicada"
                    ));

            boolean updated = requests.updateStatus(
                    requestId,
                    status.name(),
                    conn
            );

            if (!updated) {
                throw new BusinessException(
                        "No se ha podido actualizar la solicitud"
                );
            }

        } catch (SQLException | PersistenceException e) {
            throw new BusinessException(
                    "Error al acceder a la base de datos al actualizar "
                            + "la solicitud de ausencia"
            );
        }
    }
}