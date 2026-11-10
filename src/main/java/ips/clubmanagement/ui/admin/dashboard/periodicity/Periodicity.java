package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDate;
import java.util.List;

public interface Periodicity {
    /**
     * Both start and end are included
     */
    public record DateInterval(
       LocalDate start,
       LocalDate end
    ){}

    String getDisplayName();
    DateInterval getDateIntervalFor(LocalDate date);
    List<PeriodicityMember> getMembers(LocalDate date);
}
