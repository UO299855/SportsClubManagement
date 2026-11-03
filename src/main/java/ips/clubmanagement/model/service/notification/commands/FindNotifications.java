package ips.clubmanagement.model.service.notification.commands;

import java.sql.Connection;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.db.tdg.notification.NotificationGateway.NotificationDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

public class FindNotifications
        implements Command<List<NotificationDto>> {

    private final int employeeId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final NotificationGateway notifications =
            Factories.persistence.createNotificationGateway();

    public FindNotifications(int employeeId) {
        this.employeeId = employeeId;
    }

    @Override
    public List<NotificationDto> execute(Connection conn)
            throws PersistenceException {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }

        if (!employees.existsActive(employeeId, conn)) {
            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive");
        }

        return notifications.findByRecipientId(
                employeeId, conn);
    }
}
