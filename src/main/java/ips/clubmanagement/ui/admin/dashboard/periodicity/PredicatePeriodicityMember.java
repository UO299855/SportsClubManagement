package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDateTime;
import java.util.function.Predicate;

public class PredicatePeriodicityMember implements PeriodicityMember {

    private final String name;
    private final Predicate<LocalDateTime> inclusion;

    public PredicatePeriodicityMember(String name, Predicate<LocalDateTime> inclusion) {
        this.name = name;
        this.inclusion = inclusion;
    }

    @Override
    public boolean includesMoment(LocalDateTime moment) {
        return inclusion.test(moment);
    }

    @Override
    public String getName() {
        return name;
    }

}