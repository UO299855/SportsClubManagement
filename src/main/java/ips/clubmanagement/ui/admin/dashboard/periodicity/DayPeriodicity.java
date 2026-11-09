package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

public class DayPeriodicity implements Periodicity {

    private static final int HOURS_IN_DAY = 24;
    private static final DayPeriodicity INSTANCE = new DayPeriodicity();

    private DayPeriodicity() {}

    public static DayPeriodicity getInstance() {
        return INSTANCE;
    }


    @Override
    public String getDisplayName() {
        return "Por día";
    }

    @Override
    public DateInterval getDateIntervalFor(LocalDate date) {
        return new DateInterval(date, date);
    }

    @Override
    public List<PeriodicityMember> getMembers(LocalDate date) {
        return IntStream.range(0, HOURS_IN_DAY)
                .mapToObj(hour -> createMember(hour, date))
                .toList();
    }

    private PeriodicityMember createMember(int hour, LocalDate date) {
        String name = String.format("%02d:00", hour);
        return new PredicatePeriodicityMember(
                name,
                moment -> moment.toLocalDate().equals(date) && moment.getHour() == hour
        );
    }
}