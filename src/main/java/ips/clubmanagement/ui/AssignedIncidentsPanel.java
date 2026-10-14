
package ips.clubmanagement.ui;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.Serial;
import java.util.List;

public class AssignedIncidentsPanel extends AbstractReturnScreen {

    @Serial
    private static final long serialVersionUID = 1L;

    private JTable tableIncidents;
    private DefaultTableModel tableModel;

    private JButton btnClose;
    private JButton btnRequestDetails;
    private JButton btnHistory;
    private JButton btnRefresh;

    private final IncidentService service;
    private Employee selectedEmployee;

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

        tableIncidents.getSelectionModel().addListSelectionListener(
                e -> {
                    if (!e.getValueIsAdjusting()) {
                        updateButtons();
                    }
                }
        );

        JScrollPane scrollTable = new JScrollPane(tableIncidents);

        btnClose = new JButton("Cerrar incidencia");
        btnRequestDetails = new JButton("Solicitar detalles");
        btnHistory = new JButton("Ver historial");
        btnRefresh = new JButton("Actualizar");

        btnClose.addActionListener(e -> closeIncident());
        btnRequestDetails.addActionListener(e -> requestDetails());
        btnHistory.addActionListener(e -> showHistory());
        btnRefresh.addActionListener(e -> loadIncidents());

        JPanel buttonsPanel = new JPanel(
                new FlowLayout(FlowLayout.CENTER, 10, 10)
        );

        buttonsPanel.add(btnClose);
        buttonsPanel.add(btnRequestDetails);
        buttonsPanel.add(btnHistory);
        buttonsPanel.add(btnRefresh);

        panel.add(scrollTable, BorderLayout.CENTER);
        panel.add(buttonsPanel, BorderLayout.SOUTH);

        updateButtons();
    }

    private void loadIncidents() {

        tableModel.setRowCount(0);

        if (selectedEmployee == null) {
            updateButtons();
            return;
        }

        try {
            List<Object[]> incidents = service.findIncidentsAssignedTo(selectedEmployee.getId());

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
            updateButtons();

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private Integer getSelectedIncidentId() {

        int selectedRow = tableIncidents.getSelectedRow();

        if (selectedRow == -1) {
            return null;
        }

        int modelRow = tableIncidents.convertRowIndexToModel(selectedRow);

        return ((Number) tableModel.getValueAt(modelRow, 0)).intValue();
    }

    private String getSelectedIncidentStatus() {

        int selectedRow = tableIncidents.getSelectedRow();

        if (selectedRow == -1) {
            return null;
        }

        int modelRow = tableIncidents.convertRowIndexToModel(selectedRow);

        Object status = tableModel.getValueAt(modelRow, 3);

        return status == null ? null : status.toString();
    }

    private void updateButtons() {

        if (btnClose == null) {
            return;
        }

        Integer incidentId = getSelectedIncidentId();

        boolean selected = incidentId != null;

        boolean assigned = selected && "ASSIGNED".equals(getSelectedIncidentStatus());

        btnClose.setEnabled(assigned);
        btnRequestDetails.setEnabled(assigned);
        btnHistory.setEnabled(selected);
    }

    private void closeIncident() {

        Integer incidentId = getSelectedIncidentId();

        if (incidentId == null) {
            showError("Debe seleccionar una incidencia");
            return;
        }

        if (!"ASSIGNED".equals(getSelectedIncidentStatus())) {
            showError("Solo se pueden cerrar incidencias asignadas");
            return;
        }

        String resolution = JOptionPane.showInputDialog(this,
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
            service.closeIncident(incidentId, selectedEmployee.getId(), resolution
            );

            JOptionPane.showMessageDialog(this, "Incidencia cerrada correctamente",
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
            showError("Solo se pueden solicitar detalles "
                            + "de incidencias asignadas");
            return;
        }

        JTextArea txtMessage = new JTextArea(5, 30);

        txtMessage.setLineWrap(true);
        txtMessage.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(txtMessage);

        int option = JOptionPane.showConfirmDialog(
                this,
                scrollPane,
                "Solicitar más información",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.QUESTION_MESSAGE
        );

        if (option != JOptionPane.OK_OPTION) {
            return;
        }
        String message = txtMessage.getText();

        if (message.isBlank()) {
            showError("Debe introducir un mensaje");
            return;
        }

        try {
            service.requestIncidentDetails(incidentId, selectedEmployee.getId(), message);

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

    private void showHistory() {
        Integer incidentId = getSelectedIncidentId();
        if (incidentId == null) {
            showError("Debe seleccionar una incidencia");
            return;
        }

        try {
            List<Object[]> history =
                    service.findIncidentHistory(incidentId, selectedEmployee.getId());

            String[] columns = {
                    "ID",
                    "Cambio",
                    "Valor anterior",
                    "Valor nuevo",
                    "Autor ID",
                    "Autor",
                    "Fecha"
            };

            DefaultTableModel historyModel =
                    new DefaultTableModel(columns, 0) {
                        @Override
                        public boolean isCellEditable(
                                int row, int column) {
                            return false;
                        }
                    };

            for (Object[] row : history) {
                historyModel.addRow(new Object[]{
                        row[0],
                        row[1],
                        row[2],
                        row[3],
                        row[4],
                        row[5],
                        row[6]
                });
            }

            JTable historyTable = new JTable(historyModel);

            JScrollPane scrollPane =
                    new JScrollPane(historyTable);

            scrollPane.setPreferredSize(
                    new Dimension(850, 300)
            );

            JOptionPane.showMessageDialog(
                    this, scrollPane,
                    "Historial de incidencia " + incidentId,
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private void showError(String message) {

        JOptionPane.showMessageDialog(this,
                message == null ? "Se ha producido un error" : message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
