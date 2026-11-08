package ips.clubmanagement.ui.admin.dashboard.periodicity;

import java.time.LocalDateTime;

public interface PeriodicityMember {

    boolean includesMoment(LocalDateTime moment);
    String getName();
}
