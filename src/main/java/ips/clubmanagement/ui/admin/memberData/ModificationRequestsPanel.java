package ips.clubmanagement.ui.admin.memberData;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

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
    private JTable table;
    private JTable detailsTable;
    private List<RectificationService.Request> requests = List.of();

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

        JPanel requests = new JPanel(new BorderLayout(10, 10));
        requests.setBorder(BorderFactory.createTitledBorder("Solicitudes de modificación"));
        table = createTable(new String[]{"Socio", "DNI", "Fecha", "Estado"});
        requests.add(new JScrollPane(table), BorderLayout.CENTER);
        centerPanel.add(requests, BorderLayout.CENTER);

        JPanel details = new JPanel(new BorderLayout(10, 10));
        details.setBorder(BorderFactory.createTitledBorder("Datos solicitados"));
        details.setPreferredSize(new Dimension(0, 160));
        detailsTable = createTable(new String[]{"Campo", "Valor al solicitar", "Valor solicitado"});
        details.add(new JScrollPane(detailsTable), BorderLayout.CENTER);
        table.getSelectionModel().addListSelectionListener(event -> showDetails());
        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.add(details, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton accept = new JButton("Aceptar");
        JButton reject = new JButton("Rechazar");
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
            requests = new RectificationService().findAll(null);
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
            showDetails();
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar solicitudes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDetails() {
        if (detailsTable == null) return;
        DefaultTableModel model = (DefaultTableModel) detailsTable.getModel();
        model.setRowCount(0);
        int selected = table.getSelectedRow();
        if (selected < 0 || selected >= requests.size()) return;
        for (var change : requests.get(selected).changes())
            model.addRow(new Object[]{RectificationService.FIELDS.get(change.field()), change.original(), change.proposed()});
    }

    private void resolve(boolean accept) {
        int selected = table.getSelectedRow();
        if (selected < 0 || selected >= requests.size() || employee == null) return;
        String reason = null;
        if (!accept) {
            reason = JOptionPane.showInputDialog(centerPanel, "Motivo del rechazo:");
            if (reason == null) return;
        } else if (JOptionPane.showConfirmDialog(centerPanel, "¿Aceptar todos los cambios de la solicitud?",
                "Aceptar solicitud", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            new RectificationService().resolve(requests.get(selected).id(), employee.getId(), accept, reason);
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
