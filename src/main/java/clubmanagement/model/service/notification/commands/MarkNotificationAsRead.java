package clubmanagement.model.service.notification.commands;

import java.sql.Connection;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.notification.NotificationGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

public class MarkNotificationAsRead
        implements Command<Boolean> {

    private final int notificationId;
    private final int employeeId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final NotificationGateway notifications =
            Factories.persistence.createNotificationGateway();

    public MarkNotificationAsRead(
            int notificationId,
            int employeeId) {

        this.notificationId = notificationId;
        this.employeeId = employeeId;
    }

    @Override
    public Boolean execute(Connection conn)
            throws PersistenceException {

        if (notificationId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid notification id");
        }

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }

        if (!employees.existsActive(employeeId, conn)) {
            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive");
        }

        return notifications.markAsRead(
                notificationId, employeeId, conn);
    }
}
