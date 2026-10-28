package ips.clubmanagement.db.tdg.notification;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;

public interface NotificationGateway {

    record NotificationDto(
            Integer id,
            Integer recipientId,
            Integer incidentId,
            Integer actorId,
            String actorName,
            String type,
            String message,
            Timestamp createdAt,
            Timestamp readAt
    ) {}

    record NotificationCountDto(Long total) {}

    // Crear una notificación
    void add(
            int recipientId,
            int incidentId,
            Integer actorId,
            String type,
            String message,
            Connection conn
    ) throws PersistenceException;

    // Consultar las notificaciones de un empleado
    List<NotificationDto> findByRecipientId(
            int recipientId,
            Connection conn
    ) throws PersistenceException;

    // Marcar una notificación como leída
    boolean markAsRead(
            int notificationId,
            int recipientId,
            Connection conn
    ) throws PersistenceException;

    // Consultar cuántas notificaciones están sin leer
    int countUnread(
            int recipientId,
            Connection conn
    ) throws PersistenceException;


    record RecipientIdDto(Integer employeeId) {}

    List<Integer> findParticipants(
            int incidentId,
            boolean includeAssignee,
            Connection conn
    ) throws PersistenceException;


}

