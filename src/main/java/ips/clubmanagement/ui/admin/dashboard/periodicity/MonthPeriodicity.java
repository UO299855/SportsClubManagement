package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.stream.IntStream;

public class MonthPeriodicity implements Periodicity {

    private static final int DAYS_PER_WEEK = 7;
    private static final int MAX_WEEKS_IN_MONTH = 5;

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
    public List<PeriodicityMember> getMembers() {
        return IntStream.rangeClosed(1, MAX_WEEKS_IN_MONTH)
                .mapToObj(this::createMember)
                .toList();
    }

    private PeriodicityMember createMember(int weekNumber) {
        return new PredicatePeriodicityMember(
                "Semana " + weekNumber,
                moment -> weekOfMonth(moment.getDayOfMonth()) == weekNumber
        );
    }

    private int weekOfMonth(int dayOfMonth) {
        return (dayOfMonth - 1) / DAYS_PER_WEEK + 1;
    }

}