package ips.clubmanagement.model.service.notification.commands;

import java.sql.Connection;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

public class CountUnreadNotifications
        implements Command<Integer> {

    private final int employeeId;

    private final EmployeeGateway employees =
            Factories.persistence.createEmployeeGateway();

    private final NotificationGateway notifications =
            Factories.persistence.createNotificationGateway();

    public CountUnreadNotifications(int employeeId) {
        this.employeeId = employeeId;
    }

    @Override
    public Integer execute(Connection conn)
            throws PersistenceException {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "Invalid employee id");
        }

        if (!employees.existsActive(employeeId, conn)) {
            throw new IllegalArgumentException(
                    "Employee does not exist or is inactive");
        }

        return notifications.countUnread(employeeId, conn);
    }
}
