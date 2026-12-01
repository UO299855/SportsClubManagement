package ips.clubmanagement.ui.employee.incident;

import com.github.lgooddatepicker.components.DatePickerSettings;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway.OpenOrderDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.commands.RepairSchedule;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.component.ThemeAwareDatePicker;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.util.ColorUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.io.Serial;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class AssignedIncidentsPanel extends AbstractTerminalScreen<Employee> {

    private JTable tableIncidents;
    private DefaultTableModel tableModel;
    private JTextArea txtActivity;
    private JTextArea txtRequestDetails;

    private JButton btnClose;
    private JButton btnIssueRepairOrder;
    private JButton btnViewRepairOrder;
    private JButton btnExtendRepairOrder;
    private JButton btnCloseRepairOrder;
    private JButton btnRequestDetails;
    private JButton btnHistory;
    private JButton btnRefresh;

    private final IncidentService service;
    private Employee selectedEmployee;

    private boolean loadingIncidents;

    public AssignedIncidentsPanel(EmployeePanel parentPanel) {
        super(parentPanel);
        service = Factories.service.forIncident();
    }

    @Override
    public String getScreenTitle() {
        return "Gestionar incidencias asignadas";
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBackground(ColorUtil.getFromLaf(
                "Panel.background", new Color(245, 247, 250)));
        panel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        initComponents(panel);

        return panel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        loadIncidents();
    }

    private void initComponents(JPanel panel) {

        Color background = ColorUtil.getFromLaf(
                "Panel.background", new Color(245, 247, 250));
        Color primary = ColorUtil.accent(new Color(40, 91, 160));
        Color textColor = ColorUtil.getFromLaf(
                "Label.foreground", new Color(45, 55, 72));
        Color borderColor = ColorUtil.getFromLaf(
                "Component.borderColor", new Color(220, 226, 234));

        String[] columns = {
                "ID",
                "Instalación",
                "Tipo",
                "Estado",
                "Descripción",
                "Fecha",
                "Creado por"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tableIncidents = new JTable(tableModel);
        tableIncidents.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableIncidents.setAutoCreateRowSorter(true);
        tableIncidents.setRowHeight(30);
        tableIncidents.setShowVerticalLines(false);
        tableIncidents.setShowHorizontalLines(true);
        tableIncidents.setGridColor(ColorUtil.getFromLaf(
                "Table.gridColor", new Color(235, 238, 242)));
        tableIncidents.setSelectionBackground(ColorUtil.getFromLaf(
                "Table.selectionBackground", new Color(220, 234, 251)));
        tableIncidents.setSelectionForeground(textColor);
        tableIncidents.setForeground(textColor);
        tableIncidents.setFont(tableIncidents.getFont().deriveFont(13f));
        tableIncidents.setIntercellSpacing(new Dimension(8, 1));
        tableIncidents.setFillsViewportHeight(true);

        tableIncidents.getTableHeader().setPreferredSize(new Dimension(0, 36));
        tableIncidents.getTableHeader().setBackground(ColorUtil.getFromLaf(
                "TableHeader.background", new Color(235, 240, 247)));
        tableIncidents.getTableHeader().setForeground(textColor);
        tableIncidents.getTableHeader().setFont(
                tableIncidents.getTableHeader().getFont().deriveFont(Font.BOLD, 12f)
        );
        tableIncidents.getTableHeader().setReorderingAllowed(false);

        tableIncidents.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !loadingIncidents) {
                updateButtons();
                loadActivity();
            }
        });

        JScrollPane incidentsScroll = new JScrollPane(tableIncidents);

        btnIssueRepairOrder = new JButton("Emitir orden de reparación");
        btnIssueRepairOrder.addActionListener(e -> issueRepairOrder());
        btnViewRepairOrder = new JButton("Ver orden");
        btnViewRepairOrder.addActionListener(e -> showRepairOrder());
        btnExtendRepairOrder = new JButton("Ampliar orden");
        btnExtendRepairOrder.addActionListener(e -> extendRepairOrder());
        btnCloseRepairOrder = new JButton("Cerrar orden");
        btnCloseRepairOrder.addActionListener(e -> closeRepairOrder());
        JPanel incidentActions = new JPanel(new FlowLayout(FlowLayout.TRAILING, 8, 0));
        incidentActions.add(btnIssueRepairOrder);
        incidentActions.add(btnViewRepairOrder);
        incidentActions.add(btnExtendRepairOrder);
        incidentActions.add(btnCloseRepairOrder);
        JPanel incidentsPanel = new JPanel(new BorderLayout(0, 4));
        incidentsPanel.setBorder(BorderFactory.createTitledBorder("Incidencias asignadas"));
        incidentsPanel.add(incidentsScroll, BorderLayout.CENTER);
        incidentsPanel.add(incidentActions, BorderLayout.SOUTH);
        incidentsScroll.getViewport().setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));
        incidentsScroll.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));

        // Comments and history
        txtActivity = new JTextArea();
        txtActivity.setEditable(false);
        txtActivity.setLineWrap(true);
        txtActivity.setWrapStyleWord(true);
        txtActivity.setFont(txtActivity.getFont().deriveFont(13f));
        txtActivity.setForeground(textColor);
        txtActivity.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));
        txtActivity.setMargin(new Insets(12, 14, 12, 14));

        txtActivity.setText("Selecciona una incidencia para ver sus comentarios e historial.");

        JScrollPane activityScroll = new JScrollPane(txtActivity);

        activityScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Actividad de la incidencia: "
                                + "comentarios e historial"
                )
        );

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                incidentsPanel,
                activityScroll
        );

        splitPane.setResizeWeight(0.5);
        splitPane.setPreferredSize(new Dimension(850, 420));
        splitPane.setBorder(null);
        splitPane.setDividerSize(8);
        splitPane.setBackground(background);

        // Request details
        txtRequestDetails = new JTextArea(3, 30);
        txtRequestDetails.setLineWrap(true);
        txtRequestDetails.setWrapStyleWord(true);
        txtRequestDetails.setFont(txtActivity.getFont());
        txtRequestDetails.setMargin(new Insets(8, 10, 8, 10));
        txtRequestDetails.setEnabled(false);

        JPanel detailsPanel = new JPanel(new BorderLayout(10, 10));
        detailsPanel.setBorder(BorderFactory.createTitledBorder("Solicitar más información"));
        detailsPanel.setBackground(background);
        detailsPanel.add(new JScrollPane(txtRequestDetails), BorderLayout.CENTER);

        // Buttons
        btnClose = new JButton("Cerrar incidencia");
        btnRequestDetails = new JButton("Solicitar detalles");
        btnHistory = new JButton("Ver actividad completa");
        btnRefresh = new JButton("Actualizar");

        btnClose.addActionListener(e -> closeIncident());

        btnRequestDetails.addActionListener(e -> requestDetails());

        btnHistory.addActionListener(e -> showActivityDialog());

        btnRefresh.addActionListener(e -> loadIncidents());

        btnClose.setBackground(primary);
        btnClose.setForeground(ColorUtil.getFromLaf(
                "Button.default.foreground", Color.WHITE));
        btnClose.setFont(btnClose.getFont().deriveFont(Font.BOLD, 12f));
        btnClose.setFocusPainted(false);
        btnClose.setOpaque(true);
        btnClose.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        btnRequestDetails.setBackground(ColorUtil.getFromLaf(
                "Button.background", new Color(232, 240, 251)));
        btnRequestDetails.setForeground(primary);
        btnRequestDetails.setFocusPainted(false);
        btnRequestDetails.setOpaque(true);
        btnRequestDetails.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));

        btnHistory.setBackground(ColorUtil.getFromLaf(
                "Button.background", Color.WHITE));
        btnHistory.setForeground(textColor);
        btnHistory.setFocusPainted(false);
        btnHistory.setOpaque(true);
        btnHistory.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(9, 15, 9, 15)
        ));

        btnRefresh.setBackground(ColorUtil.getFromLaf(
                "Button.background", Color.WHITE));
        btnRefresh.setForeground(textColor);
        btnRefresh.setFocusPainted(false);
        btnRefresh.setOpaque(true);
        btnRefresh.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(9, 15, 9, 15)
        ));

        btnClose.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRequestDetails.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnHistory.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btnRefresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 10));
        buttonsPanel.setBackground(background);

        buttonsPanel.add(btnClose);
        buttonsPanel.add(btnRequestDetails);
        buttonsPanel.add(btnHistory);
        buttonsPanel.add(btnRefresh);

        JPanel southPanel = new JPanel(new BorderLayout(0, 4));
        southPanel.setBackground(background);
        southPanel.add(detailsPanel, BorderLayout.CENTER);
        southPanel.add(buttonsPanel, BorderLayout.SOUTH);

        panel.add(splitPane, BorderLayout.CENTER);
        panel.add(southPanel, BorderLayout.SOUTH);

        updateButtons();
    }

    private void loadIncidents() {

        Integer previouslySelected = getSelectedIncidentId();

        if (selectedEmployee == null) {
            tableModel.setRowCount(0);
            updateButtons();
            loadActivity();
            return;
        }

        try {
            List<IncidentDto> incidents = service.findIncidentsAssignedTo(selectedEmployee.getId());
            loadingIncidents = true;

            try {
                tableModel.setRowCount(0);

                for (IncidentDto row : incidents) {
                    tableModel.addRow(new Object[]{
                            row.id(),
                            row.facilityName(),
                            row.type(),
                            row.status(),
                            row.description(),
                            row.createdAt(),
                            row.employeeName()
                    });
                }

                // Restore the previous selection

                if (previouslySelected != null) {

                    for (int modelRow = 0; modelRow < tableModel.getRowCount(); modelRow++) {

                        int id = ((Number) tableModel.getValueAt(modelRow, 0)).intValue();

                        if (id == previouslySelected) {
                            int viewRow = tableIncidents.convertRowIndexToView(modelRow);

                            tableIncidents.setRowSelectionInterval(viewRow, viewRow);

                            break;
                        }
                    }
                }

            } finally {
                loadingIncidents = false;
            }

            updateButtons();
            loadActivity();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private Integer getSelectedIncidentId() {

        int viewRow = tableIncidents.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow = tableIncidents.convertRowIndexToModel(viewRow);

        return ((Number) tableModel.getValueAt(modelRow, 0)).intValue();
    }

    private String getSelectedIncidentStatus() {

        int viewRow = tableIncidents.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow = tableIncidents.convertRowIndexToModel(viewRow);

        Object status = tableModel.getValueAt(modelRow, 3);

        return status == null ? null : status.toString();
    }

    private void updateButtons() {

        if (btnClose == null) {
            return;
        }

        boolean selected = getSelectedIncidentId() != null;

        String status = getSelectedIncidentStatus();
        boolean assigned = "ASSIGNED".equals(status);

        btnClose.setEnabled(assigned);
        btnIssueRepairOrder.setEnabled(selectedEmployee != null && (assigned || "PENDING_REPLY".equals(status)));
        btnViewRepairOrder.setEnabled(false);
        if (selectedEmployee != null && selected) {
            try {
                btnViewRepairOrder.setEnabled(!service.findOpenRepairOrders(
                        getSelectedIncidentId(), selectedEmployee.getId()).isEmpty());
            } catch (RuntimeException e) {
                showError(e.getMessage());
            }
        }
        btnExtendRepairOrder.setEnabled(selectedEmployee != null && selected);
        btnCloseRepairOrder.setEnabled(selectedEmployee != null && selected);
        btnRequestDetails.setEnabled(assigned);
        txtRequestDetails.setEnabled(assigned);
        btnHistory.setEnabled(selected);
    }

    private void loadActivity() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null || selectedEmployee == null) {
            txtActivity.setText("Selecciona una incidencia para ver sus comentarios e historial.");
            return;
        }

        try {
            List<IncidentCommentDto> comments =
                    service.findIncidentComments(
                            incidentId,
                            selectedEmployee.getId()
                    );

            List<IncidentHistoryDto> history =
                    service.findIncidentHistory(
                            incidentId,
                            selectedEmployee.getId()
                    );

            List<ActivityEntry> activity = new ArrayList<>();

            // Add comments

            for (IncidentCommentDto row : comments) {

                activity.add(new ActivityEntry(
                        row.createdAt(),
                        "COMENTARIO",
                        String.valueOf(row.authorName()),
                        String.valueOf(row.content())
                ));
            }

            // Add history changes

            for (IncidentHistoryDto row : history) {

                String type = String.valueOf(row.changeType());

                String before = row.previousValue() == null
                        ? "(ninguno)"
                        : row.previousValue().toString();

                String after = row.newValue() == null
                        ? "(ninguno)"
                        : row.newValue().toString();

                String author = row.authorName() == null
                        ? "Sistema"
                        : row.authorName().toString();

                String detail = switch (type) {

                    case "STATUS" ->
                            "Estado: " + before
                                    + " → " + after;

                    case "ASSIGNMENT" ->
                            "Asignación: " + before
                                    + " → " + after;

                    default ->
                            type + ": " + before
                                    + " → " + after;
                };

                activity.add(new ActivityEntry(
                        row.createdAt(),
                        "CAMBIO",
                        author,
                        detail
                ));
            }

            // Sort comments and changes by date

            activity.sort(
                    Comparator.comparing(entry -> entry.date)
            );

            if (activity.isEmpty()) {

                txtActivity.setText(
                        "Esta incidencia todavía no tiene "
                                + "actividad registrada."
                );

                return;
            }

            SimpleDateFormat format =
                    new SimpleDateFormat(
                            "dd/MM/yyyy HH:mm:ss"
                    );

            StringBuilder text = new StringBuilder();

            for (ActivityEntry entry : activity) {

                text.append(format.format(entry.date))
                        .append(" | ")
                        .append(entry.type)
                        .append(" | ")
                        .append(entry.author)
                        .append("\n")
                        .append(entry.details)
                        .append("\n\n");
            }

            txtActivity.setText(text.toString());
            txtActivity.setCaretPosition(0);

        } catch (RuntimeException e) {

            txtActivity.setText(
                    "No se ha podido cargar la actividad."
            );

            showError(e.getMessage());
        }
    }

    private void showActivityDialog() {

        if (getSelectedIncidentId() == null) {
            return;
        }

        JTextArea text =
                new JTextArea(txtActivity.getText());

        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(text);

        scrollPane.setPreferredSize(
                new Dimension(780, 360)
        );

        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                scrollPane,
                "Actividad de la incidencia "
                        + getSelectedIncidentId(),
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void issueRepairOrder() {
        Integer incidentId = getSelectedIncidentId();
        if (incidentId == null || selectedEmployee == null) {
            return;
        }
        String title = "Emitir orden de reparación";
        LocalDateTime initial = LocalDateTime.now().plusMinutes(1).truncatedTo(ChronoUnit.MINUTES);
        DatePickerSettings settings = new DatePickerSettings(Locale.forLanguageTag("es"));
        settings.setFormatForDatesCommonEra("dd/MM/yyyy");
        settings.setAllowEmptyDates(false);
        settings.setAllowKeyboardEditing(false);
        ThemeAwareDatePicker datePicker = new ThemeAwareDatePicker(settings);
        settings.setVetoPolicy(date -> !date.isBefore(LocalDate.now()));
        datePicker.setDate(initial.toLocalDate());

        JComboBox<String> hourPicker = new JComboBox<>();
        JComboBox<String> minutePicker = new JComboBox<>();
        for (int hour = 0; hour < 24; hour++) {
            hourPicker.addItem(String.format("%02d", hour));
        }
        for (int minute = 0; minute < 60; minute++) {
            minutePicker.addItem(String.format("%02d", minute));
        }
        hourPicker.setSelectedIndex(initial.getHour());
        minutePicker.setSelectedIndex(initial.getMinute());
        JPanel timePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        timePanel.add(hourPicker);
        timePanel.add(new JLabel(" : "));
        timePanel.add(minutePicker);

        JTextField hoursField = new JTextField();
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Fecha de inicio:"));
        form.add(datePicker);
        form.add(new JLabel("Hora de inicio:"));
        form.add(timePanel);
        form.add(new JLabel("Horas-hombre estimadas:"));
        form.add(hoursField);

        while (true) {
            int choice = JOptionPane.showConfirmDialog(hostPanel.getParentWindow(), form,
                    title + " · Incidencia #" + incidentId, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.QUESTION_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
            if (datePicker.getDate() == null) {
                showError("Selecciona una fecha de inicio.");
                continue;
            }
            LocalDateTime startsAt = datePicker.getDate().atTime(hourPicker.getSelectedIndex(),
                    minutePicker.getSelectedIndex());
            if (!startsAt.isAfter(LocalDateTime.now())) {
                showError("El inicio de la reparación debe ser posterior al momento actual.");
                continue;
            }
            BigDecimal hours;
            try {
                hours = new BigDecimal(hoursField.getText().trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                showError("Introduce un número de horas válido.");
                continue;
            }
            try {
                int orderId = service.issueRepairOrder(incidentId, selectedEmployee.getId(), startsAt, hours);
                String estimatedEnd = RepairSchedule.estimatedEnd(startsAt, hours)
                        .format(DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss"));
                JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                        "Orden de reparación #" + orderId + " emitida para la incidencia #" + incidentId
                                + ".\nFin estimado: " + estimatedEnd,
                        title, JOptionPane.INFORMATION_MESSAGE);
                updateButtons();
                return;
            } catch (RuntimeException e) {
                showError(e.getMessage());
            }
        }
    }

    private void showRepairOrder() {
        Integer incidentId = getSelectedIncidentId();
        if (incidentId == null || selectedEmployee == null) {
            return;
        }
        try {
            List<OpenOrderDto> orders = service.findOpenRepairOrders(incidentId, selectedEmployee.getId());
            if (orders.isEmpty()) {
                btnViewRepairOrder.setEnabled(false);
                JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                        "La incidencia ya no tiene una orden abierta.",
                        "Orden de reparación", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int modelRow = tableIncidents.convertRowIndexToModel(tableIncidents.getSelectedRow());
            Object facility = tableModel.getValueAt(modelRow, 1);
            DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");
            StringBuilder details = new StringBuilder();
            for (OpenOrderDto order : orders) {
                if (!details.isEmpty()) {
                    details.append("\n\n");
                }
                details.append("Orden: #").append(order.id())
                        .append("\nIncidencia: #").append(incidentId)
                        .append("\nInstalación: ").append(facility)
                        .append("\nEstado: Abierta")
                        .append("\nInicio: ").append(order.startsAt() == null
                                ? "Sin fecha" : order.startsAt().format(format))
                        .append("\nFin estimado: ").append(order.estimatedEndAt() == null
                                ? "Sin calcular" : order.estimatedEndAt().format(format))
                        .append("\nDuración estimada total: ").append(order.estimatedPersonHours())
                        .append(" horas-hombre");
            }
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), details.toString(),
                    "Orden de reparación", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void extendRepairOrder() {
        Integer incidentId = getSelectedIncidentId();
        if (incidentId == null || selectedEmployee == null) {
            return;
        }
        try {
            var orders = service.findOpenRepairOrders(incidentId, selectedEmployee.getId());
            if (orders.isEmpty()) {
                JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                        "La incidencia no tiene órdenes abiertas.", "Ampliar orden", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String[] choices = orders.stream()
                    .map(this::describeRepairOrder)
                    .toArray(String[]::new);
            String selected = (String) JOptionPane.showInputDialog(hostPanel.getParentWindow(),
                    "Selecciona una orden:", "Ampliar orden", JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
            if (selected == null) {
                return;
            }
            int index = java.util.Arrays.asList(choices).indexOf(selected);
            String input = JOptionPane.showInputDialog(hostPanel.getParentWindow(),
                    "Horas-hombre adicionales (por ejemplo, 1,5):", "Ampliar orden", JOptionPane.QUESTION_MESSAGE);
            if (input == null) {
                return;
            }
            BigDecimal hours;
            try {
                hours = new BigDecimal(input.trim().replace(',', '.'));
            } catch (NumberFormatException e) {
                showError("Introduce un número de horas válido.");
                return;
            }
            int orderId = orders.get(index).id();
            service.extendRepairOrder(orderId, selectedEmployee.getId(), hours);
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "Orden #" + orderId + " ampliada.",
                    "Ampliar orden", JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void closeRepairOrder() {
        Integer incidentId = getSelectedIncidentId();
        if (incidentId == null || selectedEmployee == null) {
            return;
        }
        try {
            var orders = service.findOpenRepairOrders(incidentId, selectedEmployee.getId());
            if (orders.isEmpty()) {
                JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                        "La incidencia no tiene órdenes abiertas.", "Cerrar orden", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String[] choices = orders.stream()
                    .map(this::describeRepairOrder)
                    .toArray(String[]::new);
            String selected = (String) JOptionPane.showInputDialog(hostPanel.getParentWindow(),
                    "Selecciona una orden:", "Cerrar orden", JOptionPane.QUESTION_MESSAGE, null, choices, choices[0]);
            if (selected == null) {
                return;
            }
            int index = java.util.Arrays.asList(choices).indexOf(selected);
            int orderId = orders.get(index).id();
            service.closeRepairOrder(orderId, selectedEmployee.getId());
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "Orden #" + orderId + " cerrada.",
                    "Cerrar orden", JOptionPane.INFORMATION_MESSAGE);
            updateButtons();
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private String describeRepairOrder(OpenOrderDto order) {
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");
        String start = order.startsAt() == null ? "sin fecha" : order.startsAt().format(format);
        String end = order.estimatedEndAt() == null ? "sin calcular" : order.estimatedEndAt().format(format);
        return "Orden #" + order.id() + " · " + order.estimatedPersonHours()
                + " horas-hombre · " + start + " - " + end;
    }

    private void closeIncident() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null) {
            showError("Debe seleccionar una incidencia");
            return;
        }

        if (!"ASSIGNED".equals(getSelectedIncidentStatus())) {
            showError(
                    "Solo se pueden cerrar incidencias asignadas"
            );
            return;
        }

        String resolution = JOptionPane.showInputDialog(
                hostPanel.getParentWindow(),
                "Introduce la resolución de la incidencia:",
                "Cerrar incidencia",
                JOptionPane.QUESTION_MESSAGE
        );

        if (resolution == null) {
            return;
        }

        if (resolution.isBlank()) {
            showError("La resolución no puede estar vacía");
            return;
        }

        try {

            service.closeIncident(
                    incidentId,
                    selectedEmployee.getId(),
                    resolution
            );

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Incidencia cerrada correctamente",
                    "Incidencia",
                    JOptionPane.INFORMATION_MESSAGE
            );

            loadIncidents();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void requestDetails() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null) {
            showError("Debe seleccionar una incidencia");
            return;
        }

        if (!"ASSIGNED".equals(getSelectedIncidentStatus())) {
            showError(
                    "Solo se pueden solicitar detalles "
                            + "de incidencias asignadas"
            );
            return;
        }

        String message = txtRequestDetails.getText();

        if (message.isBlank()) {
            showError("Debe introducir un mensaje");
            return;
        }

        try {

            service.requestIncidentDetails(
                    incidentId,
                    selectedEmployee.getId(),
                    message
            );

            txtRequestDetails.setText("");

            loadIncidents();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                message == null
                        ? "Se ha producido un error"
                        : message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private static class ActivityEntry {

        final Date date;
        final String type;
        final String author;
        final String details;

        ActivityEntry(Date date, String type, String author, String details) {
            this.date = date;
            this.type = type;
            this.author = author;
            this.details = details;
        }
    }
}
