package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway.CancellationDto;

import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

final class CancellationBlockPolicy {

    private CancellationBlockPolicy() {
    }

    static LocalDateTime blockedUntil(List<CancellationDto> history) {
        Map<Integer, LocalDateTime> firstRequests = new HashMap<>();
        for (CancellationDto cancellation : history) {
            if ("VOLUNTARY".equals(cancellation.reason())) {
                firstRequests.merge(cancellation.reservationId(), cancellation.requestedAt(),
                        (first, next) -> first.isBefore(next) ? first : next);
            }
        }

        var window = new ArrayDeque<LocalDateTime>();
        LocalDateTime until = null;
        for (LocalDateTime request : firstRequests.values().stream().sorted().toList()) {
            if (until != null && request.isBefore(until)) continue;
            while (!window.isEmpty() && window.getFirst().isBefore(request.minusDays(7))) {
                window.removeFirst();
            }
            window.addLast(request);
            if (window.size() == 3) {
                until = request.plusDays(7);
                window.clear();
            }
        }
        return until;
    }
}
