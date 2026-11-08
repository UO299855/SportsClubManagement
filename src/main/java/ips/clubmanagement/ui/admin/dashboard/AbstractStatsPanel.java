package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.ui.admin.dashboard.periodicity.Periodicity;
import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import javafx.embed.swing.JFXPanel;

import javax.swing.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public abstract class AbstractStatsPanel extends JFXPanel {

    protected abstract String getTabTitle();
    protected abstract void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers);
}
