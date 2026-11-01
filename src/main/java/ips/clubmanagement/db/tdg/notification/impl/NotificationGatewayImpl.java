package ips.clubmanagement.db.tdg.notification.impl;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class NotificationGatewayImpl implements NotificationGateway {

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/notification.properties"
            );

    @Override
    public void add(
            int recipientId,
            int incidentId,
            Integer actorId,
            String type,
            String message,
            Connection conn) throws PersistenceException {

        AppDatabase.executeUpdate(
                QUERIES.getProperty("notification.insert"),
                conn,
                recipientId,
                incidentId,
                actorId,
                type,
                message
        );
    }

    @Override
    public List<NotificationDto> findByRecipientId(
            int recipientId,
            Connection conn) throws PersistenceException {

        String sql = QUERIES.getProperty(
                "notification.findByRecipientId");

        return AppDatabase.executeQueryPojo(
                NotificationDto.class,
                sql,
                conn,
                recipientId
        );
    }

    @Override
    public boolean markAsRead(
            int notificationId,
            int recipientId,
            Connection conn) throws PersistenceException {

        int updated = AppDatabase.executeUpdate(
                QUERIES.getProperty("notification.markAsRead"),
                conn,
                notificationId,
                recipientId
        );

        return updated > 0;
    }

    @Override
    public int countUnread(
            int recipientId,
            Connection conn) throws PersistenceException {

        String sql = QUERIES.getProperty(
                "notification.countUnread");

        List<NotificationCountDto> result =
                AppDatabase.executeQueryPojo(
                        NotificationCountDto.class,
                        sql,
                        conn,
                        recipientId
                );

        return result.get(0).total().intValue();
    }


    @Override
    public List<Integer> findParticipants(
            int incidentId,
            boolean includeAssignee,
            Connection conn) throws PersistenceException {

        List<RecipientIdDto> result =
                AppDatabase.executeQueryPojo(
                        RecipientIdDto.class,
                        QUERIES.getProperty(
                                "notification.findParticipants"),
                        conn,
                        incidentId,
                        includeAssignee
                );

        return result.stream()
                .map(RecipientIdDto::employeeId)
                .toList();
    }

}
