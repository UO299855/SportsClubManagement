package clubmanagement.model.service.notification;

import java.util.List;

import clubmanagement.db.tdg.notification.NotificationGateway.NotificationDto;

public interface NotificationService {

    List<NotificationDto> findNotifications(int employeeId);

    int countUnreadNotifications(int employeeId);

    boolean markNotificationAsRead(
            int notificationId,
            int employeeId
    );
}
