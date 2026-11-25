package ips.clubmanagement.ui.admin.memberData;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.member.RectificationService;
import java.util.List;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;

public class ModificationRequestsPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private Employee employee;
    private JTable pendingTable;
    private JTable resolvedTable;
    private JTable detailsTable;
    private List<RectificationService.Request> pendingRequests = List.of();
    private List<RectificationService.Request> resolvedRequests = List.of();

    public ModificationRequestsPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null && employee.getRole() == Role.DATA_MANAGER;
    }

    @Override
    public String getScreenTitle() {
        return "Consultar solicitudes de modificación";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) return centerPanel;

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel requests = new JPanel(new GridLayout(2, 1, 10, 10));
        JPanel pending = new JPanel(new BorderLayout());
        pending.setBorder(BorderFactory.createTitledBorder("Solicitudes pendientes"));
        pendingTable = createTable(new String[]{"Socio", "DNI", "Fecha", "Estado"});
        pending.add(new JScrollPane(pendingTable), BorderLayout.CENTER);
        JPanel resolved = new JPanel(new BorderLayout());
        resolved.setBorder(BorderFactory.createTitledBorder("Solicitudes resueltas"));
        resolvedTable = createTable(new String[]{"Socio", "DNI", "Fecha", "Estado"});
        resolved.add(new JScrollPane(resolvedTable), BorderLayout.CENTER);
        requests.add(pending);
        requests.add(resolved);
        centerPanel.add(requests, BorderLayout.CENTER);

        JPanel details = new JPanel(new BorderLayout(10, 10));
        details.setBorder(BorderFactory.createTitledBorder("Datos solicitados"));
        details.setPreferredSize(new Dimension(0, 160));
        detailsTable = createTable(new String[]{"Campo", "Valor antiguo", "Valor nuevo"});
        details.add(new JScrollPane(detailsTable), BorderLayout.CENTER);
        pendingTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && pendingTable.getSelectedRow() >= 0) {
                resolvedTable.clearSelection();
                showDetails();
            }
        });
        resolvedTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && resolvedTable.getSelectedRow() >= 0) {
                pendingTable.clearSelection();
                showDetails();
            }
        });
        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.add(details, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton accept = new JButton("Aceptar");
        JButton reject = new JButton("Rechazar");
        accept.setEnabled(false);
        reject.setEnabled(false);
        pendingTable.getSelectionModel().addListSelectionListener(event -> {
            boolean selected = pendingTable.getSelectedRow() >= 0;
            accept.setEnabled(selected);
            reject.setEnabled(selected);
        });
        accept.addActionListener(event -> resolve(true));
        reject.addActionListener(event -> resolve(false));
        actions.add(accept);
        actions.add(reject);
        bottom.add(actions, BorderLayout.SOUTH);
        centerPanel.add(bottom, BorderLayout.SOUTH);
        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        this.employee = employee;
        getCenterPanel();
        refresh();
    }

    private void refresh() {
        try {
            List<RectificationService.Request> requests = new RectificationService().findAll(null);
            pendingRequests = requests.stream().filter(request -> "PENDING".equals(request.status())).toList();
            resolvedRequests = requests.stream().filter(request -> !"PENDING".equals(request.status())).toList();
            fillTable(pendingTable, pendingRequests);
            fillTable(resolvedTable, resolvedRequests);
            showDetails();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar solicitudes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fillTable(JTable table, List<RectificationService.Request> requests) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (var request : requests) {
                String status = switch (request.status()) {
                    case "ACCEPTED" -> "Aceptada";
                    case "REJECTED" -> "Rechazada";
                    default -> "Pendiente";
                };
                model.addRow(new Object[]{request.memberName(), request.nif(), request.requestedAt(), status});
        }
    }

    private void showDetails() {
        if (detailsTable == null) return;
        DefaultTableModel model = (DefaultTableModel) detailsTable.getModel();
        model.setRowCount(0);
        JTable table = pendingTable.getSelectedRow() >= 0 ? pendingTable : resolvedTable;
        List<RectificationService.Request> requests = table == pendingTable ? pendingRequests : resolvedRequests;
        int selected = table.getSelectedRow();
        if (selected < 0 || selected >= requests.size()) return;
        for (var change : requests.get(selected).changes())
            model.addRow(new Object[]{RectificationService.FIELDS.get(change.field()), change.original(), change.proposed()});
    }

    private void resolve(boolean accept) {
        int selected = pendingTable.getSelectedRow();
        if (selected < 0 || selected >= pendingRequests.size() || employee == null) return;
        String reason = null;
        if (!accept) {
            reason = JOptionPane.showInputDialog(centerPanel, "Motivo del rechazo:");
            if (reason == null) return;
        } else if (JOptionPane.showConfirmDialog(centerPanel, "¿Aceptar todos los cambios de la solicitud?",
                "Aceptar solicitud", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            new RectificationService().resolve(pendingRequests.get(selected).id(), employee.getId(), accept, reason);
            refresh();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al resolver solicitud", JOptionPane.ERROR_MESSAGE);
        }
    }

    private JTable createTable(String[] columns) {
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return table;
    }
}
