package ips.clubmanagement.ui.admin.dashboard.comparison;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.periodicity.*;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.TabbedPaneUtil;
import ips.clubmanagement.util.CollectionsUtil;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class ComparativeDashboardScreen extends AbstractTerminalScreen<Employee> {

    public final static String SCREEN_NAME ="Panel comparativo";
    private AbstractComparativePanel selectedPanel;
    private Map<String, AbstractComparativePanel> statsPanelsByAlias;
    private JComboBox<Periodicity> periodicityCombo;
    private ThemeAwareDatePicker datePicker1;
    private ThemeAwareDatePicker datePicker2;

    public ComparativeDashboardScreen(HostPanel<Employee> hostPanel) {
        super(hostPanel);
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_NAME;
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(getPanelNorth(), BorderLayout.NORTH);
        panel.add(getTabbedPane(), BorderLayout.CENTER);
        return panel;
    }

    private JTabbedPane getTabbedPane() {
        JTabbedPane tabbedPane = new JTabbedPane();

        this.selectedPanel = new ComparativeVoucherSales(this);
        java.util.List<AbstractComparativePanel> statsPanels = List.of(
                selectedPanel,
                new ComparativeVoucherUsage(this),
                new ComparativeReservations(this),
                new ComparativeReceiptStats(this),
                new ComparativeIncidentStats(this),
                new ComparativeCourseStats(this)
        );
        for(var statsPanel : statsPanels) {
            statsPanel.setOnMemberClickListener(this::handleMemberClick);
            tabbedPane.addTab(statsPanel.getTabTitle(), statsPanel);
        }
        this.statsPanelsByAlias = CollectionsUtil.toMap(
                statsPanels,
                AbstractComparativePanel::getTabTitle
        );
        TabbedPaneUtil.onTabChange(tabbedPane, this::onTabChange);
        return tabbedPane;
    }

    HostPanel<Employee> getHostPanel() {
        return hostPanel;
    }


    private void onPeriodDateChange() {
        if(getTimePeriodCombo().getSelectedItem() == null) return;
        var changes1 = getChangeInfo(getDatePicker1().getDate());
        var changes2 = getChangeInfo(getDatePicker2().getDate());

        this.selectedPanel.onChange(changes1, changes2);
    }

    private AbstractComparativePanel.ChangeInfo getChangeInfo(LocalDate date) {
        var periodicity = ComboUtil.getSelected(getTimePeriodCombo());
        if(periodicity == null) throw new RuntimeException("Cannot access null periodicity");
        var members = periodicity.getMembers(date);
        var interval = periodicity.getDateIntervalFor(date);
        return new AbstractComparativePanel.ChangeInfo(
                interval.start(),
                interval.end(),
                members
        );
    }

    private void onTabChange(String newTabTitle) {
        this.selectedPanel = statsPanelsByAlias.get(newTabTitle);
        onPeriodDateChange();
    }

    private void handleMemberClick(PeriodicityMember member) {
        if (member == null) return;

        var optPeriodicity = member.createPeriodicity();
        if (optPeriodicity.isEmpty()) return;

        // Cambiar a Swing Event Dispatch Thread (EDT) ya que la llamada proviene del hilo de JavaFX
        SwingUtilities.invokeLater(() -> {
            var datePickers = List.of(getDatePicker1(), getDatePicker2());
            for(var picker : datePickers) {
                LocalDate currentDate = picker.getDate();
                var optNewDate = member.createReference(currentDate);

                // 1. Actualizar fecha de referencia
                optNewDate.ifPresent(newDate -> picker.setDate(newDate));

                // 2. Cambiar valor del combo a la nueva periodicidad
                getTimePeriodCombo().setSelectedItem(optPeriodicity.get());

                // 3. Notificar los cambios para refrescar la vista (efecto zoom)
                onPeriodDateChange();
            }
        });
    }

    private JPanel getPanelNorth() {
        JPanel panel = new JPanel();
        panel.add(new JLabel("Periodicidad: "));
        panel.add(getTimePeriodCombo());
        panel.add(new JLabel("Referencia 1: "));
        panel.add(getDatePicker1());
        panel.add(new JLabel("Referencia 2: "));
        panel.add(getDatePicker2());
        return panel;
    }

    private ThemeAwareDatePicker getDatePicker1() {
        if(this.datePicker1 != null) return this.datePicker1;
        DatePickerSettings settings = new DatePickerSettings();
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        this.datePicker1 = new ThemeAwareDatePicker(settings);
        datePicker1.setDate(LocalDate.now());

        // Only allow dates for today or before
        settings.setVetoPolicy(date -> !date.isAfter(LocalDate.now()));
        // No 'Delete' button
        settings.setAllowEmptyDates(false);

        // Listener to pick the date
        this.datePicker1.addDateChangeListener(event ->
                onPeriodDateChange()
        );
        return this.datePicker1;
    }

    private ThemeAwareDatePicker getDatePicker2() {
        if(this.datePicker2 != null) return this.datePicker2;
        DatePickerSettings settings = new DatePickerSettings();
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        this.datePicker2 = new ThemeAwareDatePicker(settings);
        datePicker2.setDate(LocalDate.now());

        // Only allow dates for today or before
        settings.setVetoPolicy(date -> !date.isAfter(LocalDate.now()));
        // No 'Delete' button
        settings.setAllowEmptyDates(false);

        // Listener to pick the date
        this.datePicker2.addDateChangeListener(event ->
                onPeriodDateChange()
        );
        return this.datePicker2;
    }

    private JComboBox<Periodicity> getTimePeriodCombo() {
        if(this.periodicityCombo != null) return this.periodicityCombo;

        var values = List.of(
                YearPeriodicity.getInstance(),
                MonthPeriodicity.getInstance(),
                WeekPeriodicity.getInstance(),
                DayPeriodicity.getInstance()
        );
        periodicityCombo = ComboUtil.comboFromValues(values);
        ComboUtil.setComboBoxDisplay(periodicityCombo, Periodicity::getDisplayName);
        ComboUtil.onSelect(periodicityCombo, e -> onPeriodDateChange());
        return this.periodicityCombo;
    }


}
