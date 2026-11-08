package ips.clubmanagement.ui.admin.dashboard;

import javax.swing.*;

public abstract class AbstractStatsPanel extends JPanel {

    abstract void onShow();
    abstract String getTabTitle();
}
