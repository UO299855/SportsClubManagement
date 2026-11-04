package ips.clubmanagement.ui.admin.incident;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

public class ManageIncidentsPanel extends AbstractReturnScreen<Employee> {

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
    private JButton btnHistory;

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

        // -------------------------
        // FILTROS
        // -------------------------

        JPanel filters = new JPanel(
                new FlowLayout(FlowLayout.LEFT));

        txtDate = new JTextField(10);
        txtDate.setToolTipText("Fecha: AAAA-MM-DD");

        cmbType = new JComboBox<>();
        cmbType.addItem("Todos");

        for (IncidentType type : IncidentType.values()) {
            cmbType.addItem(type.name());
        }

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

        // -------------------------
        // TABLA DE INCIDENCIAS
        // -------------------------

        model = new DefaultTableModel(
                new String[]{
                        "ID",
                        "Instalación",
                        "Tipo",
                        "Estado",
                        "Fecha",
                        "Creador",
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

        // -------------------------
        // DETALLES
        // -------------------------

        txtDetails = new JTextArea();
        txtDetails.setEditable(false);
        txtDetails.setLineWrap(true);
        txtDetails.setWrapStyleWord(true);

        txtDetails.setText(
                "Selecciona una incidencia para consultar sus detalles.");

        JScrollPane detailScroll =
                new JScrollPane(txtDetails);

        detailScroll.setBorder(
                BorderFactory.createTitledBorder(
                        "Información detallada"));

        JSplitPane split = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                tableScroll,
                detailScroll
        );

        split.setResizeWeight(0.65);

        // -------------------------
        // BOTONES
        // -------------------------

        btnReassign = new JButton("Reasignar incidencia");
        btnReassign.setEnabled(false);

        btnReassign.addActionListener(
                e -> reassignIncident());

        btnHistory = new JButton("Ver historial asignaciones");
        btnHistory.setEnabled(false);

        btnHistory.addActionListener(
                e -> showReassignmentHistory());

        JButton btnRefresh = new JButton("Actualizar");
        btnRefresh.addActionListener(
                e -> loadIncidents());

        lblResults = new JLabel(" ");

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttons.add(btnRefresh);
        buttons.add(btnReassign);
        buttons.add(btnHistory);

        JPanel bottom = new JPanel(new GridLayout(2, 1));
        bottom.add(lblResults);
        bottom.add(buttons);

        main.add(filters, BorderLayout.NORTH);
        main.add(split, BorderLayout.CENTER);
        main.add(bottom, BorderLayout.SOUTH);

        return main;
    }

    // -------------------------
    // DISPONIBILIDAD
    // -------------------------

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

    // -------------------------
    // CARGAR EMPLEADOS
    // -------------------------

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

    // -------------------------
    // CONSULTAR INCIDENCIAS
    // -------------------------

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

    // -------------------------
    // INCIDENCIA SELECCIONADA
    // -------------------------

    private AdminIncidentDto getSelectedIncident() {

        int viewRow = table.getSelectedRow();

        if (viewRow < 0) {
            return null;
        }

        int modelRow =
                table.convertRowIndexToModel(viewRow);

        Integer selectedId =
                (Integer) model.getValueAt(modelRow, 0);

        return incidents.stream()
                .filter(i -> Objects.equals(
                        i.id(), selectedId))
                .findFirst()
                .orElse(null);
    }

    // -------------------------
    // MOSTRAR DETALLES
    // -------------------------

    private void showDetails() {

        AdminIncidentDto incident =
                getSelectedIncident();

        if (incident == null) {

            txtDetails.setText(
                    "Selecciona una incidencia para ver sus detalles.");

            btnReassign.setEnabled(false);
            btnHistory.setEnabled(false);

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

        // Estados en los que se puede reasignar
        boolean allowed =
                "OPEN".equals(incident.status())
                        || "ASSIGNED".equals(incident.status())
                        || "PENDING_REPLY".equals(incident.status());

        btnReassign.setEnabled(allowed);

        // El historial se puede consultar siempre
        btnHistory.setEnabled(true);
    }

    // -------------------------
    // REASIGNAR INCIDENCIA
    // -------------------------

    private void reassignIncident() {

        AdminIncidentDto incident = getSelectedIncident();

        if (incident == null) {
            return;
        }

        // Opciones disponibles
        List<EmployeeOption> candidates = new ArrayList<>();

        // Nueva opción: quitar el responsable actual
        if (incident.assigneeId() != null) {

            candidates.add(
                    new EmployeeOption(
                            null,
                            "Sin asignar (quitar responsable)"
                    )
            );
        }

        // Obtener empleados activos del mismo equipo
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

                candidates.add(
                        new EmployeeOption(
                                employee.getId(),
                                employee.getName()
                        )
                );
            }
        }

        if (candidates.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this,
                    "No existen opciones de reasignación disponibles."
            );

            return;
        }

        // Seleccionar responsable o dejar sin asignar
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

        boolean unassign = selected.id() == null;

        // Mensaje de confirmación
        String message;

        if (unassign) {

            message = "¿Quitar el responsable de la incidencia #"
                    + incident.id()
                    + "?\n"
                    + "La incidencia conservará su estado actual: "
                    + incident.status();

        } else {

            message = "¿Reasignar la incidencia #"
                    + incident.id()
                    + " a " + selected.name() + "?";
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                message,
                "Confirmar cambio de responsable",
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
                    unassign
                            ? "Se ha quitado el responsable de la incidencia."
                            : "Incidencia reasignada correctamente."
            );

            loadIncidents();

        } catch (RuntimeException e) {

            showError(e.getMessage());
            loadIncidents();
        }
    }

    // -------------------------
    // HISTORIAL DE REASIGNACIONES
    // -------------------------

    private void showReassignmentHistory() {

        AdminIncidentDto incident =
                getSelectedIncident();

        if (incident == null || administrator == null) {
            return;
        }

        try {
            // Reutilizar historial existente
            List<IncidentHistoryDto> history =
                    incidentService.findReassignmentsForAdmin(
                            administrator.getId(),
                            incident.id()
                    );

            if (history.isEmpty()) {

                JOptionPane.showMessageDialog(
                        this,
                        "No hay reasignaciones registradas.",
                        "Historial",
                        JOptionPane.INFORMATION_MESSAGE
                );

                return;
            }

            // Crear tabla del historial
            DefaultTableModel historyModel =
                    new DefaultTableModel(
                            new String[]{
                                    "Fecha",
                                    "Responsable anterior",
                                    "Nuevo responsable",
                                    "Administrador"
                            }, 0) {

                        @Override
                        public boolean isCellEditable(
                                int row, int column) {
                            return false;
                        }
                    };

            SimpleDateFormat format =
                    new SimpleDateFormat("dd/MM/yyyy HH:mm");

            for (IncidentHistoryDto change : history) {

                String date = change.createdAt() == null
                        ? ""
                        : format.format(change.createdAt());

                String previous = change.previousValue() == null
                        ? "Sin asignar"
                        : "Empleado #" + change.previousValue();

                String next = change.newValue() == null
                        ? "Sin asignar"
                        : "Empleado #" + change.newValue();

                String author = change.authorName() != null
                        ? change.authorName()
                        : change.authorId() == null
                        ? "Sistema"
                        : "Empleado #" + change.authorId();

                historyModel.addRow(new Object[]{
                        date,
                        previous,
                        next,
                        author
                });
            }

            JTable historyTable =
                    new JTable(historyModel);

            historyTable.setRowHeight(28);
            historyTable.setFillsViewportHeight(true);
            historyTable.setAutoCreateRowSorter(true);

            JScrollPane scroll =
                    new JScrollPane(historyTable);

            scroll.setPreferredSize(
                    new Dimension(700, 300));

            // Mostrar ventana del historial
            JOptionPane.showMessageDialog(
                    this,
                    scroll,
                    "Reasignaciones - Incidencia #"
                            + incident.id(),
                    JOptionPane.INFORMATION_MESSAGE
            );

        } catch (RuntimeException e) {

            showError(e.getMessage());
        }
    }

    // -------------------------
    // LIMPIAR FILTROS
    // -------------------------

    private void clearFilters() {

        txtDate.setText("");
        cmbType.setSelectedIndex(0);
        cmbCreator.setSelectedIndex(0);
        cmbAssignee.setSelectedIndex(0);

        loadIncidents();
    }

    // -------------------------
    // MOSTRAR ERRORES
    // -------------------------

    private void showError(String message) {

        JOptionPane.showMessageDialog(
                this,
                message,
                "Error",
                JOptionPane.ERROR_MESSAGE
        );
    }
}
