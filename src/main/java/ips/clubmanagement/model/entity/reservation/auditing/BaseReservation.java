package ips.clubmanagement.model.entity.reservation.auditing;

import java.time.LocalDateTime;
import java.util.List;

public record BaseReservation(
    int reservationId,
    int organizerMemberId,
    List<Integer> participantIds,
    LocalDateTime reservationMadeAt,
    LocalDateTime reservationStart,
    LocalDateTime reservationEnd,
    List<CancellationInfo> cancellationInfoList
) {}
