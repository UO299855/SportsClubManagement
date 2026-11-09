package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.stream.IntStream;

public class MonthPeriodicity implements Periodicity {

    private static final MonthPeriodicity INSTANCE = new MonthPeriodicity();
    private static final int DAYS_PER_WEEK = 7;
    private static final int MAX_WEEKS_IN_MONTH = 5;

    private MonthPeriodicity() {}

    public static MonthPeriodicity getInstance() {
        return INSTANCE;
    }

    @Override
    public String getDisplayName() {
        return "Por mes";
    }

    @Override
    public DateInterval getDateIntervalFor(LocalDate date) {
        return new DateInterval(
                date.with(TemporalAdjusters.firstDayOfMonth()),
                date.with(TemporalAdjusters.lastDayOfMonth())
        );
    }

    @Override
    public List<PeriodicityMember> getMembers(LocalDate reference) {
        return IntStream.rangeClosed(1, MAX_WEEKS_IN_MONTH)
                .mapToObj(week -> createMember(week, reference))
                .toList();
    }

    private PeriodicityMember createMember(int weekNumber, LocalDate reference) {
        return new PredicatePeriodicityMember(
                "Semana " + weekNumber,
                moment -> moment.getYear() == reference.getYear()
                        && moment.getMonth() == reference.getMonth()
                        && weekOfMonth(moment.getDayOfMonth()) == weekNumber,
                WeekPeriodicity::getInstance,
                ref -> {
                    int day = Math.min((weekNumber - 1) * DAYS_PER_WEEK + 1, ref.lengthOfMonth());
                    return ref.withDayOfMonth(day);
                }
        );
    }

    private int weekOfMonth(int dayOfMonth) {
        return (dayOfMonth - 1) / DAYS_PER_WEEK + 1;
    }
}