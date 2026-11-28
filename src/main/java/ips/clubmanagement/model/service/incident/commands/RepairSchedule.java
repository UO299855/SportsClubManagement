package ips.clubmanagement.model.service.incident.commands;

import ips.clubmanagement.model.service.ClubOpeningHours;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public final class RepairSchedule {
    private static final Duration OPEN_WEEK = Duration.between(
            ClubOpeningHours.OPENING_TIME, ClubOpeningHours.CLOSING_TIME)
            .multipliedBy(ClubOpeningHours.OPEN_DAYS.size());

    private RepairSchedule() {
    }

    public static LocalDateTime estimatedEnd(LocalDateTime start, BigDecimal personHours) {
        Duration remaining = Duration.ofSeconds(personHours.multiply(BigDecimal.valueOf(3600)).longValueExact());
        LocalDateTime current = start;
        while (true) {
            if (!ClubOpeningHours.isOpenDay(current.getDayOfWeek())
                    || !current.toLocalTime().isBefore(ClubOpeningHours.CLOSING_TIME)) {
                current = current.toLocalDate().plusDays(1).atTime(ClubOpeningHours.OPENING_TIME);
                continue;
            }
            if (current.toLocalTime().isBefore(ClubOpeningHours.OPENING_TIME)) {
                current = current.toLocalDate().atTime(ClubOpeningHours.OPENING_TIME);
            }
            if (current.toLocalTime().equals(ClubOpeningHours.OPENING_TIME)) {
                long weeks = remaining.minusNanos(1).dividedBy(OPEN_WEEK);
                current = current.plusWeeks(weeks);
                remaining = remaining.minus(OPEN_WEEK.multipliedBy(weeks));
            }
            LocalDateTime close = current.toLocalDate().atTime(ClubOpeningHours.CLOSING_TIME);
            Duration available = Duration.between(current, close);
            if (remaining.compareTo(available) <= 0) {
                return current.plus(remaining);
            }
            remaining = remaining.minus(available);
            current = current.toLocalDate().plusDays(1).atTime(ClubOpeningHours.OPENING_TIME);
        }
    }
}
