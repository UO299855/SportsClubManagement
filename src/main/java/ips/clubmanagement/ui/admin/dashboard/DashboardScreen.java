package ips.clubmanagement.ui.admin.dashboard;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import java.awt.*;
import java.util.List;

public class DashboardScreen extends AbstractTerminalScreen<Employee> {
    public DashboardScreen(HostPanel<Employee> hostPanel) {
        super(hostPanel);
    }

    @Override
    public String getScreenTitle() {
        return "Panel de control";
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(getPanelNorth(), BorderLayout.NORTH);

        return panel;
    }

    private JTabbedPane getTabbedPane() {
        JTabbedPane tabbedPane = new JTabbedPane();

        return tabbedPane;
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("Periodicidad: "));
        panel.add(getTimePeriodCombo());
        return panel;
    }

    private JComboBox<String> getTimePeriodCombo() {
        var values = List.of("anual");
        return ComboUtil.comboFromValues(values);
    }
}
