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
                LocalDate.of(date.getYear(), 1,1),
                LocalDate.of(date.getYear(), 12,31)
        );
    }

    @Override
    public List<PeriodicityMember> getMembers(LocalDate date) {
        return Arrays.stream(Month.values()).map(m -> createMember(m, date)).toList();
    }

    private PeriodicityMember createMember(Month month, LocalDate date) {
        return new PredicatePeriodicityMember(
                DisplayNames.of(month),
                moment -> moment.getMonth() == month && moment.getYear() == date.getYear()
        );
    }

}