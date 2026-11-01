package ips.clubmanagement.model.service.notification.impl;

import java.util.List;

import ips.clubmanagement.db.tdg.notification.NotificationGateway.NotificationDto;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.model.service.notification.commands.CountUnreadNotifications;
import ips.clubmanagement.model.service.notification.commands.FindNotifications;
import ips.clubmanagement.model.service.notification.commands.MarkNotificationAsRead;

public class NotificationServiceImpl
        implements NotificationService {

    @Override
    public List<NotificationDto> findNotifications(
            int employeeId) {

        return CommandExecutor.execute(
                new FindNotifications(employeeId));
    }

    @Override
    public int countUnreadNotifications(int employeeId) {

        return CommandExecutor.execute(
                new CountUnreadNotifications(employeeId));
    }

    @Override
    public boolean markNotificationAsRead(
            int notificationId,
            int employeeId) {

        return CommandExecutor.execute(
                new MarkNotificationAsRead(
                        notificationId, employeeId));
    }
}
