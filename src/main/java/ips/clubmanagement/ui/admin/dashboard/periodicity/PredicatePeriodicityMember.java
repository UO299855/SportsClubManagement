package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class PredicatePeriodicityMember implements PeriodicityMember {

    private final String name;
    private final Predicate<LocalDateTime> inclusion;
    private final Supplier<Periodicity> periodicitySupplier;
    private final Function<LocalDate, LocalDate> referenceMapper;

    public PredicatePeriodicityMember(String name, Predicate<LocalDateTime> inclusion) {
        this(name, inclusion, null, null);
    }

    public PredicatePeriodicityMember(
            String name,
            Predicate<LocalDateTime> inclusion,
            Supplier<Periodicity> periodicitySupplier,
            Function<LocalDate, LocalDate> referenceMapper) {
        this.name = name;
        this.inclusion = inclusion;
        this.periodicitySupplier = periodicitySupplier;
        this.referenceMapper = referenceMapper;
    }

    @Override
    public boolean includesMoment(LocalDateTime moment) {
        return inclusion.test(moment);
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public Optional<Periodicity> createPeriodicity() {
        return Optional.ofNullable(periodicitySupplier != null ? periodicitySupplier.get() : null);
    }

    @Override
    public Optional<LocalDate> createReference(LocalDate date) {
        return Optional.ofNullable(referenceMapper != null ? referenceMapper.apply(date) : null);
    }
}