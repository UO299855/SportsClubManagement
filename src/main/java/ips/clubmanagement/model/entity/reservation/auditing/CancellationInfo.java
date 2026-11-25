package ips.clubmanagement.model.entity.reservation.auditing;

import ips.clubmanagement.model.service.reservation.ReservationService.*;

import java.time.LocalDateTime;

/**
 * Represents either a cancellation request or the  acceptance of a cancellation request
 * @param memberId Id of the member that requested the cancellation
 * @param status Type of info (requested vs accepted)
 * @param reason Reason of cancellation
 * @param voluntary Did the member request the cancellation or was it voluntary
 * @param updatedAt When the cancellation info happened
 */
public record CancellationInfo(
        int memberId,
        CancellationStatus status,
        String reason,
        boolean voluntary,
        LocalDateTime updatedAt
) {}