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

public class MyIncidentsPanel extends AbstractReturnScreen {

    @Serial
    private static final long serialVersionUID = 1L;

    private JTable tableIncidents;
    private DefaultTableModel tableModel;

    private JTextArea txtComment;
    private JButton btnAddComment;

    private final IncidentService service;
    private Employee selectedEmployee;

    public MyIncidentsPanel(EmployeePanel parentPanel) {
        super(parentPanel);
        service = Factories.service.forIncident();
    }

    @Override
    protected JPanel getCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        initComponents(panel);
        return panel;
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

    private void initComponents(JPanel panel) {

        String[] columns = {
                "ID",
                "Instalación",
                "Tipo",
                "Estado",
                "Descripción",
                "Fecha",
                "Asignado a"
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

        JScrollPane scrollTable =
                new JScrollPane(tableIncidents);


        JPanel commentPanel =
                new JPanel(new BorderLayout(10, 10));

        JLabel lblComment =
                new JLabel("Nuevo comentario:");

        txtComment =
                new JTextArea(4, 30);

        txtComment.setLineWrap(true);
        txtComment.setWrapStyleWord(true);

        JScrollPane scrollComment =
                new JScrollPane(txtComment);

        btnAddComment =
                new JButton("Añadir comentario");

        btnAddComment.addActionListener(
                e -> addComment()
        );

        commentPanel.add(
                lblComment,
                BorderLayout.NORTH
        );

        commentPanel.add(
                scrollComment,
                BorderLayout.CENTER
        );

        commentPanel.add(
                btnAddComment,
                BorderLayout.SOUTH
        );


        panel.add(
                scrollTable,
                BorderLayout.CENTER
        );

        panel.add(
                commentPanel,
                BorderLayout.SOUTH
        );
    }

    private void loadIncidents() {

        tableModel.setRowCount(0);

        List<Object[]> incidents =
                service.findIncidentsCreatedBy(this.selectedEmployee.getId());

        for (Object[] row : incidents) {
            String assigenedEmployee = row[6] != null ? row[6].toString() : "Sin asignar;";

            tableModel.addRow(new Object[]{
                    row[0],
                    row[1],
                    row[2],
                    row[3],
                    row[4],
                    row[5],
                    assigenedEmployee
            });
        }
    }

    private void addComment() {

        int selectedRow =
                tableIncidents.getSelectedRow();

        if (selectedRow == -1) {

            JOptionPane.showMessageDialog(
                    this,
                    "Debe seleccionar una incidencia",
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );

            return;
        }

        String comment =
                txtComment.getText();

        int incidentId =
                ((Number) tableModel.getValueAt(
                        selectedRow,
                        0
                )).intValue();

        try {
            service.addComment(
                    incidentId,
                    this.selectedEmployee.getId(),
                    comment
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Comentario añadido correctamente",
                    "Comentario",
                    JOptionPane.INFORMATION_MESSAGE
            );

            txtComment.setText("");

            // Por si PENDING_REPLY ha cambiado a ASSIGNED
            loadIncidents();

        } catch (IllegalArgumentException e) {

            JOptionPane.showMessageDialog(
                    this,
                    e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
