package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

public interface PeriodicityMember {

    boolean includesMoment(LocalDateTime moment);
    String getName();
    Optional<Periodicity> createPeriodicity();
    Optional<LocalDate> createReference(LocalDate date);
}
