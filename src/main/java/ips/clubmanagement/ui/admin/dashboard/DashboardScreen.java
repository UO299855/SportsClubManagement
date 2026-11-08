package ips.clubmanagement.ui.admin.dashboard;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.admin.dashboard.periodicity.MonthPeriodicity;
import ips.clubmanagement.ui.admin.dashboard.periodicity.Periodicity;
import ips.clubmanagement.ui.admin.dashboard.periodicity.WeekPeriodicity;
import ips.clubmanagement.ui.admin.dashboard.periodicity.YearPeriodicity;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.TabbedPaneUtil;
import ips.clubmanagement.util.CollectionsUtil;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class DashboardScreen extends AbstractTerminalScreen<Employee> {
    private JComboBox<Periodicity> periodicityCombo;
    private ThemeAwareDatePicker datePicker;
    private Map<String, AbstractStatsPanel> statsPanelsByAlias;
    private AbstractStatsPanel selectedPanel;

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
        panel.add(getTabbedPane(), BorderLayout.CENTER);
        return panel;
    }

    @Override
    public void onShow(Employee e) {
        onPeriodDateChange();
    }

    private JTabbedPane getTabbedPane() {
        JTabbedPane tabbedPane = new JTabbedPane();
        
        this.selectedPanel = new VoucherSalesPanel();
        List<AbstractStatsPanel> statsPanels = List.of(
                selectedPanel
        );
        for(var statsPanel : statsPanels) {
            tabbedPane.addTab(statsPanel.getTabTitle(), statsPanel);
        }
        this.statsPanelsByAlias = CollectionsUtil.toMap(
                statsPanels,
                AbstractStatsPanel::getTabTitle
        );
        TabbedPaneUtil.onTabChange(tabbedPane, this::onTabChange);
        return tabbedPane;
    }

    private void onTabChange(String newTabTitle) {
        this.selectedPanel = statsPanelsByAlias.get(newTabTitle);
        onPeriodDateChange();
    }

    private void onPeriodDateChange() {
        var selectedDate = getDatePicker().getDate();
        var selectedPeriod = ComboUtil.getSelected(getTimePeriodCombo());
        if(selectedPeriod == null) throw new IllegalStateException();

        var interval = selectedPeriod.getDateIntervalFor(selectedDate);

        this.selectedPanel.onChange(interval.start(), interval.end(), selectedPeriod.getMembers(selectedDate));
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("Periodicidad: "));
        panel.add(getTimePeriodCombo());
        panel.add(new JLabel("Fecha de referencia: "));
        panel.add(getDatePicker());
        return panel;
    }

    private ThemeAwareDatePicker getDatePicker() {
        if(this.datePicker != null) return this.datePicker;
        DatePickerSettings settings = new DatePickerSettings();
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        this.datePicker = new ThemeAwareDatePicker(settings);
        datePicker.setDate(LocalDate.now());

        // Only allow dates for today or before
        settings.setVetoPolicy(date -> !date.isAfter(LocalDate.now()));
        // No 'Delete' button
        settings.setAllowEmptyDates(false);

        // Listener to pick the date
        this.datePicker.addDateChangeListener(event ->
            onPeriodDateChange()
        );
        return this.datePicker;
    }

    private JComboBox<Periodicity> getTimePeriodCombo() {
        if(this.periodicityCombo != null) return this.periodicityCombo;
        var weekly = new WeekPeriodicity();
        var values = List.of(
                new YearPeriodicity(),
                new MonthPeriodicity(),
                weekly
        );
        periodicityCombo = ComboUtil.comboFromValues(values, weekly);
        ComboUtil.setComboBoxDisplay(periodicityCombo, Periodicity::getDisplayName);
        ComboUtil.onSelect(periodicityCombo, e -> onPeriodDateChange());
        return this.periodicityCombo;
    }
}
