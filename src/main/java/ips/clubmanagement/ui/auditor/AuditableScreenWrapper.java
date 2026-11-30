package ips.clubmanagement.ui.auditor;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.model.entity.Auditor;
import ips.clubmanagement.model.periodicity.*;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.ComboUtil;
import ips.clubmanagement.ui.util.DialogUtil;
import ips.clubmanagement.ui.util.GbcUtil;
import ips.clubmanagement.ui.util.PanelUtil;
import ips.clubmanagement.util.JsonUtils;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class AuditableScreenWrapper extends AbstractTerminalScreen<Auditor> {

    private static final DateTimeFormatter AUDIT_FILE_TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS");

    private final AuditableScreen screen;
    private JComboBox<Periodicity> periodicityCombo;
    private ThemeAwareDatePicker datePicker;
    private JPanel contentPanel;
    private JButton serializeButton;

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
        contentPanel.add(getPanelSouth(), BorderLayout.SOUTH);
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
        ComboUtil.onSelect(periodicityCombo, e -> {
            onPeriodDateChange();
            getSerializeButton().setEnabled(true);
        });
        return this.periodicityCombo;
    }

    private JPanel getPanelSouth() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.add(
            new JLabel(),
            GbcUtil.hSplit(0.9,0,0)
        );
        panel.add(
            getSerializeButton(),
            GbcUtil.hSplit(.0,0,1)
        );
        return panel;
    }

    private JButton getSerializeButton() {
        if(this.serializeButton != null) return this.serializeButton;
        this.serializeButton = new JButton("Descargar resultados");
        this.serializeButton.setEnabled(false);
        this.serializeButton.addActionListener(
                e -> serializeResults()
        );
        return this.serializeButton;
    }

    private void serializeResults() {
        this.serializeButton.setEnabled(false);

        JDialog dialog = new JDialog(
                this.hostPanel.getParentWindow(),
                "Descarga de resultados",
                Dialog.ModalityType.APPLICATION_MODAL
        );
        JLabel statusLabel = new JLabel("Serializando...", SwingConstants.CENTER);
        dialog.add(statusLabel);
        dialog.setSize(320, 120);
        dialog.setLocationRelativeTo(this.hostPanel.getParentWindow());
        dialog.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);

        final boolean[] serializationFinished = {false};
        dialog.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent event) {
                if (serializationFinished[0]) {
                    dialog.dispose();
                }
            }
        });

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws IOException {
                Path folder = Path.of("auditing", screen.getResultsFolderName());
                Files.createDirectories(folder);
                Path file = createTimestampedFile(folder);
                JsonUtils.writeToFile(screen.getResults(), file.toFile());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Serialización terminada.");
                    serializationFinished[0] = true;
                    Timer closeTimer = new Timer(1500, event -> dialog.dispose());
                    closeTimer.setRepeats(false);
                    closeTimer.start();
                } catch (Exception exception) {
                    dialog.dispose();
                    DialogUtil.showError(
                            hostPanel.getParentWindow(),
                            "No se han podido guardar los resultados",
                            "Error");
                } finally {
                    serializeButton.setEnabled(true);
                }
            }
        };
        worker.execute();
        dialog.setVisible(true);
    }

    private Path createTimestampedFile(Path folder) throws IOException {
        String timestamp = LocalDateTime.now().format(AUDIT_FILE_TIMESTAMP);
        int suffix = 0;

        while (true) {
            String filename = timestamp + (suffix == 0 ? "" : "_" + suffix) + ".json";
            Path file = folder.resolve(filename);
            try {
                Files.createFile(file);
                return file;
            } catch (FileAlreadyExistsException exception) {
                suffix++;
            }
        }
    }

}
