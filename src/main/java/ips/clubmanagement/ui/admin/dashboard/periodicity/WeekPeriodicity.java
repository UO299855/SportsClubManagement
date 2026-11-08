package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;

public class WeekPeriodicity implements Periodicity {

    private static final int DAYS_AFTER_MONDAY_TO_SUNDAY = 6;

    @Override
    public String getDisplayName() {
        return "Por semana";
    }

    @Override
    public DateInterval getDateIntervalFor(LocalDate date) {
        var monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        return new DateInterval(monday, monday.plusDays(DAYS_AFTER_MONDAY_TO_SUNDAY));
    }

    @Override
    public List<PeriodicityMember> getMembers() {
        return Arrays.stream(DayOfWeek.values()).map(this::createMember).toList();
    }

    private PeriodicityMember createMember(DayOfWeek day) {
        return new PredicatePeriodicityMember(
                DisplayNames.of(day),
                moment -> moment.getDayOfWeek() == day
        );
    }

}