package ips.clubmanagement.ui.employee.incident;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.incident.IncidentService;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.util.ColorUtil;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.Serial;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class MyIncidentsPanel extends AbstractTerminalScreen<Employee> {

    @Serial
    private static final long serialVersionUID = 1L;

    private JTable tableIncidents;
    private DefaultTableModel tableModel;

    private JTextArea txtActivity;
    private JTextArea txtComment;
    private JButton btnAddComment;

    private final IncidentService service;
    private Employee selectedEmployee;

    public MyIncidentsPanel(EmployeePanel parentPanel) {
        super(parentPanel);
        service = Factories.service.forIncident();
    }

    @Override
    public String getScreenTitle() {
        return "Ver mis incidencias";
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        loadIncidents();
    }

    @Override
    public JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        initComponents(panel);
        return panel;
    }

    private void initComponents(JPanel panel) {
        Color background = ColorUtil.getFromLaf(
                "Panel.background", new Color(245, 247, 250));
        Color primary = ColorUtil.accent(new Color(40, 91, 160));
        Color textColor = ColorUtil.getFromLaf(
                "Label.foreground", new Color(45, 55, 72));
        Color borderColor = ColorUtil.getFromLaf(
                "Component.borderColor", new Color(220, 226, 234));

        panel.setBackground(background);
        panel.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));

        String[] columns = {
                "ID", "Instalación", "Tipo", "Estado",
                "Descripción", "Fecha", "Asignado a"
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

        tableIncidents.getSelectionModel()
                .addListSelectionListener(e -> {
                    if (!e.getValueIsAdjusting()) {
                        loadActivity();
                    }
                });

        JScrollPane scrollIncidents = new JScrollPane(tableIncidents);

        scrollIncidents.setBorder(BorderFactory.createTitledBorder("Mis incidencias"));
        scrollIncidents.getViewport().setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));
        scrollIncidents.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));

        // Comments and history
        txtActivity = new JTextArea();
        txtActivity.setEditable(false);
        txtActivity.setLineWrap(true);
        txtActivity.setWrapStyleWord(true);
        txtActivity.setText("Selecciona una incidencia para ver sus comentarios e historial.");
        txtActivity.setFont(txtActivity.getFont().deriveFont(13f));
        txtActivity.setForeground(textColor);
        txtActivity.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));
        txtActivity.setMargin(new Insets(12, 14, 12, 14));

        JScrollPane scrollActivity = new JScrollPane(txtActivity);

        scrollActivity.setBorder(
                BorderFactory.createTitledBorder("Actividad de la incidencia: comentarios e historial"));

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                scrollIncidents,
                scrollActivity
        );

        splitPane.setResizeWeight(0.50);
        splitPane.setPreferredSize(new Dimension(850, 400));
        splitPane.setBorder(null);
        splitPane.setDividerSize(8);
        splitPane.setBackground(background);

        // New comment

        JPanel commentPanel = new JPanel(new BorderLayout(10, 10));

        commentPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Nuevo comentario"),
                BorderFactory.createEmptyBorder(6, 10, 10, 10)
        ));
        commentPanel.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));

        txtComment = new JTextArea(3, 30);
        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);
        txtComment.setFont(txtComment.getFont().deriveFont(13f));
        txtComment.setForeground(textColor);
        txtComment.setMargin(new Insets(10, 12, 10, 12));

        btnAddComment = new JButton("Añadir comentario");
        btnAddComment.setEnabled(false);
        btnAddComment.addActionListener(e -> addComment());
        btnAddComment.setBackground(primary);
        btnAddComment.setForeground(ColorUtil.getFromLaf(
                "Button.default.foreground", Color.WHITE));
        btnAddComment.setFocusPainted(false);
        btnAddComment.setOpaque(true);
        btnAddComment.setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        btnAddComment.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JButton btnRefresh = new JButton("Actualizar");
        btnRefresh.addActionListener(e -> loadIncidents());
        btnRefresh.setFocusPainted(false);
        btnRefresh.setBackground(ColorUtil.getFromLaf(
                "Button.background", new Color(242, 245, 249)));
        btnRefresh.setForeground(textColor);
        btnRefresh.setOpaque(true);
        btnRefresh.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(borderColor),
                BorderFactory.createEmptyBorder(8, 17, 8, 17)
        ));
        btnRefresh.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
        buttons.setBackground(ColorUtil.getFromLaf(
                "TextField.background", Color.WHITE));

        buttons.add(btnRefresh);
        buttons.add(btnAddComment);

        JScrollPane scrollComment = new JScrollPane(txtComment);
        scrollComment.setBorder(BorderFactory.createLineBorder(borderColor));

        commentPanel.add(scrollComment, BorderLayout.CENTER);
        commentPanel.add(buttons, BorderLayout.SOUTH);

        panel.add(splitPane, BorderLayout.CENTER);
        panel.add(commentPanel, BorderLayout.SOUTH);
    }

    private Integer getSelectedIncidentId() {

        int selectedRow = tableIncidents.getSelectedRow();

        if (selectedRow < 0) {
            return null;
        }

        int modelRow = tableIncidents.convertRowIndexToModel(
                selectedRow
        );

        return ((Number) tableModel.getValueAt(modelRow, 0)).intValue();
    }

    private void loadIncidents() {

        Integer previouslySelected = getSelectedIncidentId();
        tableModel.setRowCount(0);

        if (selectedEmployee == null) {
            loadActivity();
            return;
        }

        try {
            List<IncidentDto> incidents = service.findIncidentsCreatedBy(selectedEmployee.getId());

            for (IncidentDto row : incidents) {
                tableModel.addRow(new Object[]{
                        row.id(),
                        row.facilityName(),
                        row.type(),
                        row.status(),
                        row.description(),
                        row.createdAt(),
                        row.employeeName() != null ? row.employeeName() : "Sin asignar"
                });
            }

            // Restore selected incident after refreshing

            if (previouslySelected != null) {
                for (int modelRow = 0; modelRow < tableModel.getRowCount(); modelRow++) {

                    int id = ((Number) tableModel.getValueAt(modelRow, 0)).intValue();

                    if (id == previouslySelected) {
                        int viewRow = tableIncidents.convertRowIndexToView(modelRow);

                        tableIncidents.setRowSelectionInterval( viewRow, viewRow);

                        break;
                    }
                }
            }

            loadActivity();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void loadActivity() {

        Integer incidentId = getSelectedIncidentId();

        btnAddComment.setEnabled(incidentId != null && selectedEmployee != null);

        if (incidentId == null || selectedEmployee == null) {
            txtActivity.setText("Selecciona una incidencia para ver sus comentarios e historial.");
            return;
        }

        try {
            List<IncidentCommentDto> comments = service.findIncidentComments(incidentId, selectedEmployee.getId());

            List<IncidentHistoryDto> history = service.findIncidentHistory(incidentId, selectedEmployee.getId());

            List<ActivityEntry> activity = new ArrayList<>();

            // Add comments
            for (IncidentCommentDto row : comments) {

                Date date = row.createdAt();
                String author = String.valueOf(row.authorName());
                String content = String.valueOf(row.content());

                activity.add(new ActivityEntry(
                        date,
                        "COMENTARIO",
                        author,
                        content
                ));
            }

            // Add status and assignment changes

            for (IncidentHistoryDto row : history) {

                Date date = row.createdAt();

                String changeType = String.valueOf(row.changeType());

                String oldValue = row.previousValue() == null
                        ? "(ninguno)"
                        : row.previousValue().toString();

                String newValue = row.newValue() == null
                        ? "(ninguno)"
                        : row.newValue().toString();

                String author = row.authorName() == null
                        ? "Sistema"
                        : row.authorName().toString();

                String details = switch (changeType) {

                    case "STATUS" ->
                            "Estado: " + oldValue
                                    + " → " + newValue;

                    case "ASSIGNMENT" ->
                            "Asignación: " + oldValue
                                    + " → " + newValue;

                    default ->
                            changeType + ": " + oldValue
                                    + " → " + newValue;
                };

                activity.add(new ActivityEntry(date, "CAMBIO", author, details));
            }

            // Sort all activity chronologically

            activity.sort(Comparator.comparing(entry -> entry.date));

            if (activity.isEmpty()) {
                txtActivity.setText("Esta incidencia todavía no tiene actividad registrada.");
                return;
            }

            SimpleDateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");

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
            showError(e.getMessage());
        }
    }

    private void addComment() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null) {
            showError("Debe seleccionar una incidencia");
            return;
        }

        String comment = txtComment.getText();

        if (comment == null || comment.isBlank()) {
            showError("El comentario no puede estar vacío");
            return;
        }

        try {
            service.addComment(incidentId, selectedEmployee.getId(), comment);

            txtComment.setText("");

            // Refresh status, history and comments
            loadIncidents();

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "Comentario añadido correctamente",
                    "Comentario",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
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

        //Objeto auxiliar de presentación
        ActivityEntry(Date date, String type, String author, String details) {
            this.date = date;
            this.type = type;
            this.author = author;
            this.details = details;
        }
    }
}