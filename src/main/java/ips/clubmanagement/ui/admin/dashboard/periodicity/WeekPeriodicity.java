package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;

public class WeekPeriodicity implements Periodicity {

    private static final int DAYS_AFTER_MONDAY_TO_SUNDAY = 6;
    private static final WeekPeriodicity INSTANCE = new WeekPeriodicity();

    private WeekPeriodicity() {}

    public static WeekPeriodicity getInstance() {
        return INSTANCE;
    }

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
    public List<PeriodicityMember> getMembers(LocalDate date) {
        return Arrays.stream(DayOfWeek.values()).map(
                d -> createMember(d, date)
        ).toList();
    }

    private PeriodicityMember createMember(DayOfWeek day, LocalDate date) {
        return new PredicatePeriodicityMember(
                DisplayNames.of(day),
                moment -> moment.getDayOfWeek() == day
                        && moment.getMonth() == date.getMonth()
                        && moment.getYear() == date.getYear(),
                DayPeriodicity::getInstance,
                ref -> {
                    var monday = ref.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                    return monday.plusDays(day.ordinal());
                }
        );
    }

}