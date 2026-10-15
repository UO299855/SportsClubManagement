
package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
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

public class AssignedIncidentsPanel extends AbstractReturnScreen {

    @Serial
    private static final long serialVersionUID = 1L;

    private JTable tableIncidents;
    private DefaultTableModel tableModel;
    private JTextArea txtActivity;

    private JButton btnClose;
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
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));

        initComponents(panel);

        return panel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;
        loadIncidents();
    }

    private void initComponents(JPanel panel) {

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
        tableIncidents.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );
        tableIncidents.setAutoCreateRowSorter(true);

        tableIncidents.getSelectionModel()
                .addListSelectionListener(e -> {
                    if (!e.getValueIsAdjusting() && !loadingIncidents) {
                        updateButtons();
                        loadActivity();
                    }
                });

        JScrollPane incidentsScroll =
                new JScrollPane(tableIncidents);

        incidentsScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Incidencias asignadas"
                )
        );

        // Comments and history

        txtActivity = new JTextArea();
        txtActivity.setEditable(false);
        txtActivity.setLineWrap(true);
        txtActivity.setWrapStyleWord(true);

        txtActivity.setText(
                "Selecciona una incidencia para ver sus "
                        + "comentarios e historial."
        );

        JScrollPane activityScroll =
                new JScrollPane(txtActivity);

        activityScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Actividad de la incidencia: "
                                + "comentarios e historial"
                )
        );

        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                incidentsScroll,
                activityScroll
        );

        splitPane.setResizeWeight(0.5);
        splitPane.setPreferredSize(
                new Dimension(850, 420)
        );

        // Buttons

        btnClose = new JButton("Cerrar incidencia");
        btnRequestDetails = new JButton("Solicitar detalles");
        btnHistory = new JButton("Ver actividad completa");
        btnRefresh = new JButton("Actualizar");

        btnClose.addActionListener(e -> closeIncident());

        btnRequestDetails.addActionListener(
                e -> requestDetails()
        );

        btnHistory.addActionListener(
                e -> showActivityDialog()
        );

        btnRefresh.addActionListener(
                e -> loadIncidents()
        );

        JPanel buttonsPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 10)
        );

        buttonsPanel.add(btnClose);
        buttonsPanel.add(btnRequestDetails);
        buttonsPanel.add(btnHistory);
        buttonsPanel.add(btnRefresh);

        panel.add(splitPane, BorderLayout.CENTER);
        panel.add(buttonsPanel, BorderLayout.SOUTH);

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
            List<Object[]> incidents =
                    service.findIncidentsAssignedTo(
                            selectedEmployee.getId()
                    );

            loadingIncidents = true;

            try {
                tableModel.setRowCount(0);

                for (Object[] row : incidents) {
                    tableModel.addRow(new Object[]{
                            row[0],
                            row[1],
                            row[2],
                            row[3],
                            row[4],
                            row[5],
                            row[6]
                    });
                }

                // Restore the previous selection

                if (previouslySelected != null) {

                    for (int modelRow = 0;
                         modelRow < tableModel.getRowCount();
                         modelRow++) {

                        int id = ((Number) tableModel.getValueAt(
                                modelRow, 0
                        )).intValue();

                        if (id == previouslySelected) {

                            int viewRow =
                                    tableIncidents.convertRowIndexToView(
                                            modelRow
                                    );

                            tableIncidents.setRowSelectionInterval(
                                    viewRow, viewRow
                            );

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

        int modelRow =
                tableIncidents.convertRowIndexToModel(viewRow);

        return ((Number) tableModel.getValueAt(
                modelRow, 0
        )).intValue();
    }

    private String getSelectedIncidentStatus() {

        int viewRow = tableIncidents.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow =
                tableIncidents.convertRowIndexToModel(viewRow);

        Object status = tableModel.getValueAt(
                modelRow, 3
        );

        return status == null ? null : status.toString();
    }

    private void updateButtons() {

        if (btnClose == null) {
            return;
        }

        boolean selected =
                getSelectedIncidentId() != null;

        boolean assigned = selected
                && "ASSIGNED".equals(
                getSelectedIncidentStatus()
        );

        btnClose.setEnabled(assigned);
        btnRequestDetails.setEnabled(assigned);
        btnHistory.setEnabled(selected);
    }

    private void loadActivity() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null || selectedEmployee == null) {

            txtActivity.setText(
                    "Selecciona una incidencia para ver sus "
                            + "comentarios e historial."
            );

            return;
        }

        try {

            List<Object[]> comments =
                    service.findIncidentComments(
                            incidentId,
                            selectedEmployee.getId()
                    );

            List<Object[]> history =
                    service.findIncidentHistory(
                            incidentId,
                            selectedEmployee.getId()
                    );

            List<ActivityEntry> activity = new ArrayList<>();

            // Add comments

            for (Object[] row : comments) {

                activity.add(new ActivityEntry(
                        (Date) row[4],
                        "COMENTARIO",
                        String.valueOf(row[2]),
                        String.valueOf(row[3])
                ));
            }

            // Add history changes

            for (Object[] row : history) {

                String type = String.valueOf(row[1]);

                String before = row[2] == null
                        ? "(ninguno)"
                        : row[2].toString();

                String after = row[3] == null
                        ? "(ninguno)"
                        : row[3].toString();

                String author = row[5] == null
                        ? "Sistema"
                        : row[5].toString();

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
                        (Date) row[6],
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
                this,
                scrollPane,
                "Actividad de la incidencia "
                        + getSelectedIncidentId(),
                JOptionPane.INFORMATION_MESSAGE
        );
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
                this,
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
                    this,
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

        JTextArea messageArea = new JTextArea(5, 30);

        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);

        int option = JOptionPane.showConfirmDialog(
                this,
                new JScrollPane(messageArea),
                "Solicitar más información",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }

        String message = messageArea.getText();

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

            JOptionPane.showMessageDialog(
                    this,
                    "Solicitud enviada correctamente",
                    "Incidencia",
                    JOptionPane.INFORMATION_MESSAGE
            );

            loadIncidents();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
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

        ActivityEntry(
                Date date,
                String type,
                String author,
                String details) {

            this.date = date;
            this.type = type;
            this.author = author;
            this.details = details;
        }
    }
}
