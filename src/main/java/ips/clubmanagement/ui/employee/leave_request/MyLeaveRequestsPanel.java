
package ips.clubmanagement.ui.employee.leave_request;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;

import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.employee.EmployeePanel;
import ips.clubmanagement.ui.util.DateUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

public class MyLeaveRequestsPanel extends AbstractTerminalScreen<Employee> {

    private static final String TITLE = "Mis solicitudes de ausencia";
    private static final String MESSAGE_INVALID_EMPLOYEE =
            "No se ha seleccionado un empleado válido.";
    private static final String MESSAGE_INVALID_DATES =
            "Introduce las fechas con el formato dd/MM/yyyy.";
    private static final String MESSAGE_INVALID_RANGE =
            "La fecha inicial del filtro no puede ser posterior a la fecha final.";
    private static final String MESSAGE_LOAD_ERROR =
            "No se han podido cargar las solicitudes.";
    private static final String MESSAGE_NO_REQUESTS =
            "No hay solicitudes que coincidan con los filtros.";

    private final LeaveRequestService service;

    private Employee selectedEmployee;
    private JPanel centerPanel;

    private JTextField txtStartDateFrom;
    private JTextField txtStartDateTo;
    private JComboBox<String> cmbStatus;
    private JTable tblRequests;
    private DefaultTableModel tableModel;

    private List<LeaveRequest> requests = new ArrayList<>();

    public MyLeaveRequestsPanel(EmployeePanel employeePanel) {
        super(employeePanel);
        service = Factories.service.createLeaveRequestService();
    }

    @Override
    public String getScreenTitle() {
        return TITLE;
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(
                BorderFactory.createEmptyBorder(20, 20, 20, 20)
        );

        txtStartDateFrom = new JTextField(10);
        txtStartDateTo = new JTextField(10);

        cmbStatus = new JComboBox<>();
        cmbStatus.addItem("Todos");
        cmbStatus.addItem("Pendiente");
        cmbStatus.addItem("Aprobada");
        cmbStatus.addItem("Rechazada");

        JPanel filters = new JPanel(new GridLayout(2, 3, 10, 8));
        filters.add(new JLabel("Inicio de vacaciones desde:"));
        filters.add(new JLabel("Inicio de vacaciones hasta:"));
        filters.add(new JLabel("Estado:"));
        filters.add(txtStartDateFrom);
        filters.add(txtStartDateTo);
        filters.add(cmbStatus);

        JButton btnFilter = new JButton("Filtrar");
        btnFilter.addActionListener(event -> applyFilters());

        JButton btnClear = new JButton("Limpiar filtros");
        btnClear.addActionListener(event -> clearFilters());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttons.add(btnFilter);
        buttons.add(btnClear);

        JPanel top = new JPanel(new BorderLayout(10, 10));
        top.add(filters, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);

        tableModel = new DefaultTableModel(
                new Object[]{
                        "Referencia",
                        "Fecha de inicio",
                        "Fecha de fin",
                        "Tipo de ausencia",
                        "Estado"
                },
                0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        tblRequests = new JTable(tableModel);
        tblRequests.setFillsViewportHeight(true);
        tblRequests.setAutoCreateRowSorter(true);

        centerPanel.add(top, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(tblRequests), BorderLayout.CENTER);

        return centerPanel;
    }

    @Override
    public void onShow(Employee selectedEmployee) {
        this.selectedEmployee = selectedEmployee;

        if (txtStartDateFrom != null) {
            clearFilters();
        }

        loadRequests();
    }

    private void loadRequests() {
        if (selectedEmployee == null || selectedEmployee.getId() == null) {
            showError(MESSAGE_INVALID_EMPLOYEE);
            return;
        }

        try {
            requests = service.findByEmployeeId(selectedEmployee.getId());
            applyFilters();
        } catch (RuntimeException exception) {
            showError(MESSAGE_LOAD_ERROR);
        }
    }

    private void applyFilters() {
        if (selectedEmployee == null || selectedEmployee.getId() == null) {
            showError(MESSAGE_INVALID_EMPLOYEE);
            return;
        }

        LocalDate startDateFrom;
        LocalDate startDateTo;

        try {
            startDateFrom = parseOptionalDate(txtStartDateFrom.getText());
            startDateTo = parseOptionalDate(txtStartDateTo.getText());
        } catch (DateTimeParseException exception) {
            showError(MESSAGE_INVALID_DATES);
            return;
        }

        if (startDateFrom != null && startDateTo != null
                && startDateFrom.isAfter(startDateTo)) {
            showError(MESSAGE_INVALID_RANGE);
            return;
        }

        String selectedStatus = (String) cmbStatus.getSelectedItem();

        List<LeaveRequest> filteredRequests = requests.stream()
                .filter(request -> {
                    LocalDate startDate = request.getStartDate();

                    if (startDate == null) {
                        return false;
                    }

                    if (startDateFrom != null
                            && startDate.isBefore(startDateFrom)) {
                        return false;
                    }

                    if (startDateTo != null
                            && startDate.isAfter(startDateTo)) {
                        return false;
                    }

                    return matchesStatus(request, selectedStatus);
                })
                .toList();

        updateTable(filteredRequests);
    }

    private LocalDate parseOptionalDate(String text) {
        String value = text.trim();

        if (value.isEmpty()) {
            return null;
        }

        return LocalDate.parse(value, DateUtil.SPAIN_DATE);
    }

    private boolean matchesStatus(
            LeaveRequest request,
            String selectedStatus) {

        if (selectedStatus == null || "Todos".equals(selectedStatus)) {
            return true;
        }

        LeaveStatus status = request.getStatus();

        if (status == null) {
            return false;
        }

        return switch (selectedStatus) {
            case "Pendiente" -> status == LeaveStatus.PENDING;
            case "Aprobada" -> status == LeaveStatus.APPROVED;
            case "Rechazada" -> status == LeaveStatus.REJECTED;
            default -> true;
        };
    }

    private void updateTable(List<LeaveRequest> filteredRequests) {
        tableModel.setRowCount(0);

        for (LeaveRequest request : filteredRequests) {
            tableModel.addRow(new Object[]{
                    request.getId(),
                    formatDate(request.getStartDate()),
                    formatDate(request.getEndDate()),
                    getLeaveTypeLabel(request.getType()),
                    getStatusLabel(request.getStatus())
            });
        }

        if (filteredRequests.isEmpty()) {
            setTableMessage();
        }
    }

    private void setTableMessage() {
        tableModel.addRow(new Object[]{
                "",
                "",
                "",
                MESSAGE_NO_REQUESTS,
                ""
        });
    }

    private String formatDate(LocalDate date) {
        if (date == null) {
            return "";
        }

        return date.format(DateUtil.SPAIN_DATE);
    }

    private String getLeaveTypeLabel(LeaveType type) {
        if (type == null) {
            return "";
        }

        return switch (type) {
            case VACATION -> "Vacaciones";
            case PERSONAL_LEAVE -> "Permiso personal";
        };
    }

    private String getStatusLabel(LeaveStatus status) {
        if (status == null) {
            return "";
        }

        return switch (status) {
            case PENDING -> "Pendiente";
            case APPROVED -> "Aprobada";
            case REJECTED -> "Rechazada";
        };
    }

    private void clearFilters() {
        if (txtStartDateFrom == null
                || txtStartDateTo == null
                || cmbStatus == null) {
            return;
        }

        txtStartDateFrom.setText("");
        txtStartDateTo.setText("");
        cmbStatus.setSelectedIndex(0);

        if (requests != null) {
            updateTable(requests);
        }
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(
                hostPanel.getParentWindow(),
                message,
                TITLE,
                JOptionPane.ERROR_MESSAGE
        );
    }
}