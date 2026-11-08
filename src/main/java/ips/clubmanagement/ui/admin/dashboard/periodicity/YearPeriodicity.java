package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.time.Month;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;

public class YearPeriodicity implements Periodicity {

    @Override
    public String getDisplayName() {
        return "Por año";
    }

    @Override
    public DateInterval getDateIntervalFor(LocalDate date) {
        return new DateInterval(
                date.with(TemporalAdjusters.firstDayOfYear()),
                date.with(TemporalAdjusters.lastDayOfYear())
        );
    }

    @Override
    public List<PeriodicityMember> getMembers() {
        return Arrays.stream(Month.values()).map(this::createMember).toList();
    }

    private PeriodicityMember createMember(Month month) {
        return new PredicatePeriodicityMember(
                DisplayNames.of(month),
                moment -> moment.getMonth() == month
        );
    }

}