package ips.clubmanagement.ui.admin.incident;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

public class ManageIncidentsPanel extends AbstractReturnScreen {

    private final IncidentService incidentService =
            Factories.service.forIncident();

    private final EmployeeService employeeService =
            Factories.service.createEmployeeService();

    private Employee administrator;
    private List<AdminIncidentDto> incidents = List.of();

    private JTable table;
    private DefaultTableModel model;
    private JTextField txtDate;
    private JComboBox<String> cmbType;
    private JComboBox<EmployeeOption> cmbCreator;
    private JComboBox<EmployeeOption> cmbAssignee;
    private JTextArea txtDetails;
    private JLabel lblResults;
    private JButton btnReassign;

    private record EmployeeOption(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    public ManageIncidentsPanel(AdminPanel parent) {
        super(parent);
    }

    @Override
    public String getScreenTitle() {
        return "Consultar y reasignar incidencias";
    }

    @Override
    protected JPanel getCenterPanel() {

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Filtros
        JPanel filters = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        txtDate = new JTextField(10);
        txtDate.setToolTipText("Fecha: AAAA-MM-DD");

        cmbType = new JComboBox<>(new String[]{
                "Todos",
                "FACILITIES",
                "PLATFORM",
                "ECONOMIC",
                "OTHER"
        });

        cmbCreator = new JComboBox<>();
        cmbAssignee = new JComboBox<>();

        filters.add(new JLabel("Fecha (AAAA-MM-DD):"));
        filters.add(txtDate);

        filters.add(new JLabel("Tipo:"));
        filters.add(cmbType);

        filters.add(new JLabel("Creador:"));
        filters.add(cmbCreator);

        filters.add(new JLabel("Responsable:"));
        filters.add(cmbAssignee);

        JButton btnSearch = new JButton("Buscar");
        btnSearch.addActionListener(e -> loadIncidents());

        JButton btnClear = new JButton("Limpiar filtros");
        btnClear.addActionListener(e -> clearFilters());

        filters.add(btnSearch);
        filters.add(btnClear);

        // Tabla de incidencias
        model = new DefaultTableModel(
                new String[]{
                        "ID", "Instalación", "Tipo",
                        "Estado", "Fecha", "Creador",
                        "Responsable"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(28);
        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                showDetails();
            }
        });

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Incidencias registradas"));

        // Detalles
        txtDetails = new JTextArea();
        txtDetails.setEditable(false);
        txtDetails.setLineWrap(true);
        txtDetails.setWrapStyleWord(true);
        txtDetails.setText(
                "Selecciona una incidencia para consultar sus detalles.");

        JScrollPane detailScroll = new JScrollPane(txtDetails);
        detailScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Información detallada"));

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                tableScroll,
                detailScroll
        );

        split.setResizeWeight(0.65);

        // Acciones
        btnReassign = new JButton("Reasignar incidencia");
        btnReassign.setEnabled(false);
        btnReassign.addActionListener(e -> reassignIncident());

        JButton btnRefresh = new JButton("Actualizar");
        btnRefresh.addActionListener(e -> loadIncidents());

        lblResults = new JLabel(" ");

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));
        buttons.add(btnRefresh);
        buttons.add(btnReassign);

        JPanel bottom = new JPanel(new GridLayout(2, 1));
        bottom.add(lblResults);
        bottom.add(buttons);

        main.add(filters, BorderLayout.NORTH);
        main.add(split, BorderLayout.CENTER);
        main.add(bottom, BorderLayout.SOUTH);

        return main;
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null
                && employee.isActive()
                && employee.getRole() == Role.ADMIN;
    }

    @Override
    public void onShow(Employee employee) {

        this.administrator = employee;

        if (!isAvailable(employee)) {
            return;
        }

        loadEmployees();
        loadIncidents();
    }

    private void loadEmployees() {

        cmbCreator.removeAllItems();
        cmbAssignee.removeAllItems();

        cmbCreator.addItem(
                new EmployeeOption(null, "Todos"));
        cmbAssignee.addItem(
                new EmployeeOption(null, "Todos"));

        for (Employee employee :
                employeeService.findAllEmployees()) {

            if (!employee.isActive()) {
                continue;
            }

            EmployeeOption option = new EmployeeOption(
                    employee.getId(),
                    employee.getName()
            );

            cmbCreator.addItem(option);
            cmbAssignee.addItem(option);
        }
    }

    private void loadIncidents() {

        if (administrator == null) {
            return;
        }

        try {
            LocalDate date = null;

            if (!txtDate.getText().isBlank()) {
                date = LocalDate.parse(
                        txtDate.getText().trim());
            }

            IncidentType type = null;

            if (cmbType.getSelectedIndex() > 0) {
                type = IncidentType.valueOf(
                        (String) cmbType.getSelectedItem());
            }

            EmployeeOption creator =
                    (EmployeeOption) cmbCreator.getSelectedItem();

            EmployeeOption assignee =
                    (EmployeeOption) cmbAssignee.getSelectedItem();

            Integer creatorId =
                    creator == null ? null : creator.id();

            Integer assigneeId =
                    assignee == null ? null : assignee.id();

            incidents = incidentService.findIncidentsForAdmin(
                    administrator.getId(),
                    date,
                    type,
                    creatorId,
                    assigneeId
            );

            model.setRowCount(0);

            for (AdminIncidentDto incident : incidents) {

                model.addRow(new Object[]{
                        incident.id(),
                        incident.facilityName(),
                        incident.type(),
                        incident.status(),
                        incident.createdAt(),
                        incident.creatorName(),
                        incident.assigneeName() == null
                                ? "Sin asignar"
                                : incident.assigneeName()
                });
            }

            lblResults.setText(
                    incidents.isEmpty()
                            ? "No existen incidencias que cumplan los filtros."
                            : "Incidencias encontradas: "
                            + incidents.size());

            table.clearSelection();
            showDetails();

        } catch (DateTimeParseException e) {
            showError(
                    "Fecha incorrecta. Utiliza AAAA-MM-DD.");
        } catch (RuntimeException e) {
            showError(e.getMessage());
        }
    }

    private AdminIncidentDto getSelectedIncident() {

        int viewRow = table.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow =
                table.convertRowIndexToModel(viewRow);

        if (modelRow >= incidents.size()) {
            return null;
        }

        return incidents.get(modelRow);
    }

    private void showDetails() {

        AdminIncidentDto incident =
                getSelectedIncident();

        if (incident == null) {
            txtDetails.setText(
                    "Selecciona una incidencia para ver sus detalles.");
            btnReassign.setEnabled(false);
            return;
        }

        txtDetails.setText(
                "Incidencia #" + incident.id()
                        + "\nInstalación: " + incident.facilityName()
                        + "\nTipo: " + incident.type()
                        + "\nEstado: " + incident.status()
                        + "\nFecha: " + incident.createdAt()
                        + "\nCreador: " + incident.creatorName()
                        + "\nResponsable: "
                        + (incident.assigneeName() == null
                        ? "Sin asignar"
                        : incident.assigneeName())
                        + "\n\nDescripción:\n"
                        + incident.description()
        );


        boolean allowed =
                "OPEN".equals(incident.status())
                        || "ASSIGNED".equals(incident.status())
                        || "PENDING_REPLY".equals(incident.status());

        btnReassign.setEnabled(allowed);
    }

    private void reassignIncident() {

        AdminIncidentDto incident =
                getSelectedIncident();

        if (incident == null) {
            return;
        }

        // Empleados activos del mismo equipo,
        // excluyendo al responsable actual.
        List<EmployeeOption> candidates =
                new ArrayList<>();

        for (Employee employee :
                employeeService.findAllEmployees()) {

            if (!employee.isActive()
                    || employee.getTeam() == null) {
                continue;
            }

            boolean sameTeam = Objects.equals(
                    employee.getTeam().getId(),
                    incident.teamId()
            );

            boolean sameEmployee = Objects.equals(
                    employee.getId(),
                    incident.assigneeId()
            );

            if (sameTeam && !sameEmployee) {
                candidates.add(new EmployeeOption(
                        employee.getId(),
                        employee.getName()
                ));
            }
        }

        if (candidates.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "No existen empleados disponibles "
                            + "del mismo equipo.");
            return;
        }

        EmployeeOption selected =
                (EmployeeOption) JOptionPane.showInputDialog(
                        this,
                        "Selecciona el nuevo responsable:",
                        "Reasignar incidencia #" + incident.id(),
                        JOptionPane.QUESTION_MESSAGE,
                        null,
                        candidates.toArray(),
                        candidates.get(0)
                );

        if (selected == null) {
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "¿Reasignar la incidencia #"
                        + incident.id()
                        + " a " + selected.name() + "?",
                "Confirmar reasignación",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            incidentService.reassignIncident(
                    administrator.getId(),
                    incident.id(),
                    selected.id()
            );

            JOptionPane.showMessageDialog(
                    this,
                    "Incidencia reasignada correctamente.");

            loadIncidents();

        } catch (RuntimeException e) {
            showError(e.getMessage());
            loadIncidents();
        }
    }

    private void clearFilters() {

        txtDate.setText("");
        cmbType.setSelectedIndex(0);
        cmbCreator.setSelectedIndex(0);
        cmbAssignee.setSelectedIndex(0);

        loadIncidents();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
