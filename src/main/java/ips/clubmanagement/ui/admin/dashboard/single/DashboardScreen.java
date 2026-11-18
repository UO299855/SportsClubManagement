package ips.clubmanagement.ui.admin.dashboard.single;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.ui.admin.dashboard.periodicity.*;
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

public class DashboardScreen extends AbstractTerminalScreen<Employee> {

    public final static String SCREEN_NAME = "Detalles únicos";

    private JComboBox<Periodicity> periodicityCombo;
    private ThemeAwareDatePicker datePicker;
    private Map<String, AbstractStatsPanel> statsPanelsByAlias;
    private AbstractStatsPanel selectedPanel;

    JFrame getParentWindow(){
        return hostPanel.getParentWindow();
    }

    public DashboardScreen(HostPanel<Employee> hostPanel) {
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

    @Override
    public void onShow(Employee e) {
        onPeriodDateChange();
    }

    HostPanel<Employee> getHostPanel() {
        return hostPanel;
    }

    private JTabbedPane getTabbedPane() {
        JTabbedPane tabbedPane = new JTabbedPane();
        
        this.selectedPanel = new VoucherSalesPanel(this);
        List<AbstractStatsPanel> statsPanels = List.of(
                selectedPanel,
                new VoucherUsagePanel(this),
                new ReservationPanel(this),
                new CourseStatsPanel(this),
                new ReceiptStatsPanel(this),
                new IncidentStatsPanel(this)
        );
        for(var statsPanel : statsPanels) {
            statsPanel.setOnMemberClickListener(this::handleMemberClick);
            tabbedPane.addTab(statsPanel.getTabTitle(), statsPanel);
        }
        this.statsPanelsByAlias = CollectionsUtil.toMap(
                statsPanels,
                AbstractStatsPanel::getTabTitle
        );
        TabbedPaneUtil.onTabChange(tabbedPane, this::onTabChange);
        return tabbedPane;
    }

    private void handleMemberClick(PeriodicityMember member) {
        if (member == null) return;

        var optPeriodicity = member.createPeriodicity();
        if (optPeriodicity.isEmpty()) return;

        // Cambiar a Swing Event Dispatch Thread (EDT) ya que la llamada proviene del hilo de JavaFX
        SwingUtilities.invokeLater(() -> {
            LocalDate currentDate = getDatePicker().getDate();
            var optNewDate = member.createReference(currentDate);

            // 1. Actualizar fecha de referencia
            optNewDate.ifPresent(newDate -> getDatePicker().setDate(newDate));

            // 2. Cambiar valor del combo a la nueva periodicidad
            getTimePeriodCombo().setSelectedItem(optPeriodicity.get());

            // 3. Notificar los cambios para refrescar la vista (efecto zoom)
            onPeriodDateChange();
        });
    }

    private void onTabChange(String newTabTitle) {
        this.selectedPanel = statsPanelsByAlias.get(newTabTitle);
        onPeriodDateChange();
    }

    private void onPeriodDateChange() {
        var selectedDate = getDatePicker().getDate();
        var selectedPeriod = ComboUtil.getSelected(getTimePeriodCombo());
        if(selectedPeriod == null) return;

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
