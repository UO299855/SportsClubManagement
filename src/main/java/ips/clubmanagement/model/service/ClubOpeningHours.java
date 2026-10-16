package ips.clubmanagement.model.service;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

public class ClubOpeningHours {
    public static final Set<DayOfWeek> OPEN_DAYS = Set.of(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
    );

    public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
    public static final LocalTime CLOSING_TIME = LocalTime.of(20, 0);

    private ClubOpeningHours() {
    }

    public static boolean isOpenDay(DayOfWeek day) {
        return OPEN_DAYS.contains(day);
    }
}
