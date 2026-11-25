package ips.clubmanagement.ui.auditor;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.periodicity.*;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.util.List;

public class AuditableScreenWrapper extends AbstractTerminalScreen<Auditor> {

    private final AuditableScreen screen;
    private JComboBox<Periodicity> periodicityCombo;
    private ThemeAwareDatePicker datePicker;
    private JPanel contentPanel;

    public AuditableScreenWrapper(HostPanel<Auditor> hostPanel, AuditableScreen screen) {
        super(hostPanel);
        this.screen = screen;
    }

    @Override
    public void onShow(Auditor a) {
        onPeriodDateChange();
    }

    @Override
    public String getScreenTitle() {
        return screen.getScreenTitle();
    }

    @Override
    public JPanel getCenterPanel() {
        if(this.contentPanel != null) return this.contentPanel;
        contentPanel = new JPanel(new BorderLayout());
        contentPanel.add(getPanelNorth(), BorderLayout.NORTH);
        contentPanel.add(screen.getCenterPanel(), BorderLayout.CENTER);
        return this.contentPanel;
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

        settings.setVetoPolicy(date -> !date.isAfter(LocalDate.now()));
        settings.setAllowEmptyDates(false);

        this.datePicker.addDateChangeListener(event ->
                onPeriodDateChange()
        );
        return this.datePicker;
    }

    private void onPeriodDateChange() {
        var selectedDate = getDatePicker().getDate();
        var selectedPeriod = ComboUtil.getSelected(getTimePeriodCombo());
        if(selectedPeriod == null) return;

        var interval = selectedPeriod.getDateIntervalFor(selectedDate);
        screen.updateInfo(interval.start(), interval.end());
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
