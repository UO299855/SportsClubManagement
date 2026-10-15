
package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.db.tdg.IncidentGateway.IncidentDto;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.Serial;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;

public class MyIncidentsPanel extends AbstractReturnScreen {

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
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        initComponents(panel);
        return panel;
    }

    private void initComponents(JPanel panel) {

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

        tableIncidents.getSelectionModel()
                .addListSelectionListener(e -> {
                    if (!e.getValueIsAdjusting()) {
                        loadActivity();
                    }
                });

        JScrollPane scrollIncidents = new JScrollPane(tableIncidents);

        scrollIncidents.setBorder(BorderFactory.createTitledBorder("Mis incidencias"));

        // Comments and history
        txtActivity = new JTextArea();
        txtActivity.setEditable(false);
        txtActivity.setLineWrap(true);
        txtActivity.setWrapStyleWord(true);
        txtActivity.setText("Selecciona una incidencia para ver sus comentarios e historial.");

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

        // New comment

        JPanel commentPanel = new JPanel(new BorderLayout(10, 10));

        commentPanel.setBorder(BorderFactory.createTitledBorder("Nuevo comentario"));

        txtComment = new JTextArea(3, 30);
        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);

        btnAddComment = new JButton("Añadir comentario");
        btnAddComment.setEnabled(false);
        btnAddComment.addActionListener(e -> addComment());

        JButton btnRefresh = new JButton("Actualizar");
        btnRefresh.addActionListener(e -> loadIncidents());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        buttons.add(btnRefresh);
        buttons.add(btnAddComment);

        commentPanel.add(new JScrollPane(txtComment), BorderLayout.CENTER);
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
                    this,
                    "Comentario añadido correctamente",
                    "Comentario",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this,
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
