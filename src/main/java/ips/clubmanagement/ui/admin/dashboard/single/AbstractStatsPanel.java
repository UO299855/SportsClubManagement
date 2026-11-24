package ips.clubmanagement.ui.admin.dashboard.single;

import ips.clubmanagement.ui.admin.dashboard.periodicity.PeriodicityMember;
import javafx.embed.swing.JFXPanel;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

public abstract class AbstractStatsPanel extends JFXPanel {

    public abstract String getTabTitle();
    public abstract void onChange(LocalDate start, LocalDate end, List<PeriodicityMember> periodicityMembers);

    private Consumer<PeriodicityMember> onMemberClickListener;

    public void setOnMemberClickListener(Consumer<PeriodicityMember> listener) {
        this.onMemberClickListener = listener;
    }

    protected void notifyMemberClick(PeriodicityMember member) {
        if (onMemberClickListener != null) {
            onMemberClickListener.accept(member);
        }
    }
}
