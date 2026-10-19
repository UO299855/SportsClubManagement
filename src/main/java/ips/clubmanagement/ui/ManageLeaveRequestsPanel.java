package ips.clubmanagement.ui;

import ips.clubmanagement.db.tdg.LeaveRequestGateway.LeaveRequestDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.ui.admin.AdminPanel;
import ips.clubmanagement.ui.contract.AbstractReturnScreen;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class ManageLeaveRequestsPanel extends AbstractReturnScreen {

    private static final String SCREEN_TITLE =
            "Gestión de solicitudes de ausencia";

    private static final String[] COLUMN_NAMES = {
            "Referencia",
            "Empleado",
            "Equipo",
            "Fecha de inicio",
            "Fecha de fin",
            "Tipo",
            "Estado"
    };

    private static final String NO_TEAM = "Ninguno";
    private static final String NO_EMPLOYEE = "Empleado no disponible";
    private static final String ERROR_LOADING =
            "No se han podido cargar las solicitudes pendientes.";
    private static final String NO_SELECTION =
            "Selecciona una solicitud de la tabla.";
    private static final String APPROVE_CONFIRMATION =
            "¿Quieres aceptar la solicitud seleccionada?";
    private static final String REJECT_CONFIRMATION =
            "¿Quieres rechazar la solicitud seleccionada?";
    private static final String APPROVE_SUCCESS =
            "La solicitud se ha aceptado correctamente.";
    private static final String REJECT_SUCCESS =
            "La solicitud se ha rechazado correctamente.";
    private static final String ERROR_UPDATING =
            "No se ha podido actualizar la solicitud.";

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final LeaveRequestService lrservice;
    private final EmployeeService employeeService;

    private JPanel centerPanel;
    private JTable requestsTable;
    private DefaultTableModel tableModel;
    private JLabel statusLabel;

    public ManageLeaveRequestsPanel(AdminPanel parent) {
        super(parent);
        lrservice = Factories.service.createLeaveRequestService();
        employeeService = Factories.service.createEmployeeService();
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_TITLE;
    }

    @Override
    protected JPanel getCenterPanel() {
        if (centerPanel == null) {
            centerPanel = new JPanel(new BorderLayout(10, 10));
            centerPanel.setBorder(
                    BorderFactory.createEmptyBorder(10, 10, 10, 10));

            tableModel = new DefaultTableModel(COLUMN_NAMES, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };

            requestsTable = new JTable(tableModel);
            requestsTable.setAutoCreateRowSorter(true);
            requestsTable.setFillsViewportHeight(true);
            requestsTable.setSelectionMode(
                    javax.swing.ListSelectionModel.SINGLE_SELECTION);

            centerPanel.add(
                    new JScrollPane(requestsTable),
                    BorderLayout.CENTER);

            statusLabel = new JLabel(" ");
            statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
            centerPanel.add(statusLabel, BorderLayout.SOUTH);

            JButton approveButton = new JButton("Aceptar solicitud");
            approveButton.addActionListener(
                    event -> updateSelectedRequest(LeaveStatus.APPROVED));

            JButton rejectButton = new JButton("Rechazar solicitud");
            rejectButton.addActionListener(
                    event -> updateSelectedRequest(LeaveStatus.REJECTED));

            JButton refreshButton = new JButton("Actualizar");
            refreshButton.addActionListener(
                    event -> loadPendingRequests());

            JPanel buttonPanel = new JPanel(
                    new FlowLayout(FlowLayout.RIGHT));
            buttonPanel.add(refreshButton);
            buttonPanel.add(approveButton);
            buttonPanel.add(rejectButton);

            centerPanel.add(buttonPanel, BorderLayout.NORTH);
        }

        return centerPanel;
    }

    public void onShow(Employee employee) {
        loadPendingRequests();
    }

    private void loadPendingRequests() {
        tableModel.setRowCount(0);

        try {
            List<LeaveRequest> requests = lrservice.findAllPending();

            for (LeaveRequest request : requests) {
                Employee employee = request.getEmployee();

                String employeeName = employee == null
                        ? NO_EMPLOYEE
                        : employee.getName();

                String teamName = employee == null || employee.getTeam() == null
                        ? NO_TEAM
                        : employee.getTeam().getName();

                tableModel.addRow(new Object[]{
                        request.getId(),
                        employeeName,
                        teamName,
                        request.getStartDate(),
                        request.getEndDate(),
                        request.getType(),
                        request.getStatus()
                });
            }


            statusLabel.setText(
                    requests.isEmpty()
                            ? "No hay solicitudes pendientes."
                            : "Solicitudes pendientes: " + requests.size());

        } catch (RuntimeException exception) {
            tableModel.setRowCount(0);
            statusLabel.setText(ERROR_LOADING);
        }
    }

    private void updateSelectedRequest(LeaveStatus newStatus) {
        int selectedRow = requestsTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    NO_SELECTION,
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        int modelRow = requestsTable.convertRowIndexToModel(selectedRow);
        Integer requestId = (Integer) tableModel.getValueAt(modelRow, 0);

        String confirmationMessage = newStatus == LeaveStatus.APPROVED
                ? APPROVE_CONFIRMATION
                : REJECT_CONFIRMATION;

        int confirmation = JOptionPane.showConfirmDialog(
                centerPanel,
                confirmationMessage,
                "Confirmar acción",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE);

        if (confirmation != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            lrservice.updateStatus(requestId, newStatus);

            String successMessage = newStatus == LeaveStatus.APPROVED
                    ? APPROVE_SUCCESS
                    : REJECT_SUCCESS;

            JOptionPane.showMessageDialog(
                    centerPanel,
                    successMessage,
                    "Operación completada",
                    JOptionPane.INFORMATION_MESSAGE);

            loadPendingRequests();

        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    ERROR_UPDATING,
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private Optional<Employee> findEmployee(Integer employeeId) {
        if (employeeId == null) {
            return Optional.empty();
        }

        return employeeService.findById(employeeId);
    }
}