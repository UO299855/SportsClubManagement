package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway.CancellationDto;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class CancellationBlockPolicy {

    private CancellationBlockPolicy() {
    }

    static LocalDateTime blockedUntil(List<CancellationDto> history) {
        List<LocalDateTime> completed = new ArrayList<>();
        for (CancellationDto cancellation : history) {
            if ("VOLUNTARY".equals(cancellation.reason())
                    && "COMPLETED".equals(cancellation.status())
                    && cancellation.resolvedAt() != null) {
                completed.add(cancellation.resolvedAt());
            }
        }

        completed.sort(Comparator.naturalOrder());
        LocalDateTime until = null;
        for (int i = 2; i < completed.size(); i++) {
            LocalDateTime first = completed.get(i - 2);
            LocalDateTime third = completed.get(i);
            if (!third.isAfter(first.plusDays(7))) {
                LocalDateTime candidate = third.plusDays(7);
                if (until == null || candidate.isAfter(until)) {
                    until = candidate;
                }
            }
        }
        return until;
    }
}
