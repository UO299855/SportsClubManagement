package ips.clubmanagement.ui.admin.memberData;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.service.member.RectificationService;
import ips.clubmanagement.model.service.member.DataDeletionService;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;

public class ModificationRequestsPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;
    private Employee employee;
    private JTable pendingTable;
    private JTable resolvedTable;
    private record RequestRow(RectificationService.Request modification, DataDeletionService.Request deletion) {
        boolean isDeletion() { return deletion != null; }
        String date() { return isDeletion() ? deletion.requestedAt() : modification.requestedAt(); }
    }
    private List<RequestRow> pendingRequests = List.of();
    private List<RequestRow> resolvedRequests = List.of();

    public ModificationRequestsPanel(AbstractSectionPanel<Employee> parent) {
        super(parent);
    }

    @Override
    public boolean isAvailable(Employee employee) {
        return employee != null && employee.getRole() == Role.DATA_MANAGER;
    }

    @Override
    public String getScreenTitle() {
        return "Consultar solicitudes de datos";
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) return centerPanel;

        centerPanel = new JPanel(new BorderLayout(10, 15));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel requests = new JPanel(new GridLayout(2, 1, 10, 10));
        JPanel pending = new JPanel(new BorderLayout());
        pending.setBorder(BorderFactory.createTitledBorder("Solicitudes pendientes"));
        pendingTable = createTable(new String[]{"Socio", "DNI", "Tipo", "Fecha", "Estado"});
        pending.add(new JScrollPane(pendingTable), BorderLayout.CENTER);
        JPanel resolved = new JPanel(new BorderLayout());
        resolved.setBorder(BorderFactory.createTitledBorder("Solicitudes resueltas"));
        resolvedTable = createTable(new String[]{"Socio", "DNI", "Tipo", "Fecha", "Estado"});
        resolved.add(new JScrollPane(resolvedTable), BorderLayout.CENTER);
        requests.add(pending);
        requests.add(resolved);
        centerPanel.add(requests, BorderLayout.CENTER);

        pendingTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && pendingTable.getSelectedRow() >= 0) {
                resolvedTable.clearSelection();
            }
        });
        resolvedTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting() && resolvedTable.getSelectedRow() >= 0) {
                pendingTable.clearSelection();
            }
        });
        addDetailsListener(pendingTable);
        addDetailsListener(resolvedTable);
        JButton view = new JButton("Ver solicitud");
        view.setEnabled(false);
        pendingTable.getSelectionModel().addListSelectionListener(event ->
                view.setEnabled(pendingTable.getSelectedRow() >= 0 || resolvedTable.getSelectedRow() >= 0));
        resolvedTable.getSelectionModel().addListSelectionListener(event ->
                view.setEnabled(pendingTable.getSelectedRow() >= 0 || resolvedTable.getSelectedRow() >= 0));
        view.addActionListener(event -> showDetails(pendingTable.getSelectedRow() >= 0 ? pendingTable : resolvedTable));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton accept = new JButton("Aceptar");
        JButton reject = new JButton("Rechazar");
        accept.setEnabled(false);
        reject.setEnabled(false);
        pendingTable.getSelectionModel().addListSelectionListener(event -> {
            boolean selected = pendingTable.getSelectedRow() >= 0;
            accept.setEnabled(selected);
            reject.setEnabled(selected && pendingTable.getSelectedRow() < pendingRequests.size()
                    && !pendingRequests.get(pendingTable.getSelectedRow()).isDeletion());
        });
        accept.addActionListener(event -> resolve(true));
        reject.addActionListener(event -> resolve(false));
        actions.add(view);
        actions.add(accept);
        actions.add(reject);
        centerPanel.add(actions, BorderLayout.SOUTH);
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
            List<RequestRow> pending = new ArrayList<>();
            List<RequestRow> resolved = new ArrayList<>();
            for (var request : new RectificationService().findAll(null))
                ("PENDING".equals(request.status()) ? pending : resolved).add(new RequestRow(request, null));
            for (var request : new DataDeletionService().findAll())
                (request.resolved() ? resolved : pending).add(new RequestRow(null, request));
            pending.sort(Comparator.comparing(RequestRow::date).reversed());
            resolved.sort(Comparator.comparing(RequestRow::date).reversed());
            pendingRequests = pending;
            resolvedRequests = resolved;
            fillTable(pendingTable, pendingRequests);
            fillTable(resolvedTable, resolvedRequests);
        } catch (RuntimeException e) {
            JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al consultar solicitudes", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void fillTable(JTable table, List<RequestRow> requests) {
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        model.setRowCount(0);
        for (var request : requests) {
                String status = request.isDeletion() ? (request.deletion().resolved() ? "Aceptada"
                        : request.deletion().overdue() ? "Fuera de plazo" : "Pendiente")
                        : switch (request.modification().status()) {
                    case "ACCEPTED" -> "Aceptada";
                    case "REJECTED" -> "Rechazada";
                    default -> "Pendiente";
                };
                model.addRow(new Object[]{request.isDeletion() ? request.deletion().memberName() : request.modification().memberName(),
                        request.isDeletion() ? request.deletion().nif() : request.modification().nif(),
                        request.isDeletion() ? "Eliminación" : "Modificación", request.date(), status});
        }
    }

    private void addDetailsListener(JTable table) {
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getButton() == MouseEvent.BUTTON1 && event.getClickCount() == 2
                        && table.rowAtPoint(event.getPoint()) >= 0)
                    showDetails(table);
            }
        });
    }

    private void showDetails(JTable table) {
        List<RequestRow> requests = table == pendingTable ? pendingRequests : resolvedRequests;
        int selected = table.getSelectedRow();
        if (selected < 0 || selected >= requests.size()) return;
        if (requests.get(selected).isDeletion()) {
            JOptionPane.showMessageDialog(centerPanel, "Solicitud de eliminación de los datos del socio.", "Datos solicitados",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        JTable detailsTable = createTable(new String[]{"Campo", "Valor antiguo", "Valor nuevo"});
        DefaultTableModel model = (DefaultTableModel) detailsTable.getModel();
        for (var change : requests.get(selected).modification().changes())
            model.addRow(new Object[]{RectificationService.FIELDS.get(change.field()), change.original(), change.proposed()});
        JScrollPane details = new JScrollPane(detailsTable);
        details.setPreferredSize(new Dimension(600, 160));
        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.add(details, BorderLayout.CENTER);
        if ("REJECTED".equals(requests.get(selected).modification().status())) {
            JTextArea reason = new JTextArea(requests.get(selected).modification().reason());
            reason.setEditable(false);
            reason.setLineWrap(true);
            reason.setWrapStyleWord(true);
            reason.setBorder(BorderFactory.createTitledBorder("Motivo del rechazo"));
            content.add(reason, BorderLayout.SOUTH);
        }
        JOptionPane.showMessageDialog(centerPanel, content, "Datos solicitados", JOptionPane.PLAIN_MESSAGE);
    }

    private void resolve(boolean accept) {
        int selected = pendingTable.getSelectedRow();
        if (selected < 0 || selected >= pendingRequests.size() || employee == null) return;
        RequestRow request = pendingRequests.get(selected);
        if (request.isDeletion()) {
            if (!accept || JOptionPane.showConfirmDialog(centerPanel,
                    "Se anonimizarán los datos de " + request.deletion().memberName()
                    + " y dejará de poder acceder. ¿Continuar?", "Aceptar solicitud",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
            try {
                new DataDeletionService().accept(request.deletion().id(), employee.getId());
                refresh();
                JOptionPane.showMessageDialog(centerPanel, "Los datos del socio se han anonimizado.");
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(centerPanel, e.getMessage(), "Error al resolver solicitud", JOptionPane.ERROR_MESSAGE);
            }
            return;
        }
        String reason = null;
        if (!accept) {
            reason = JOptionPane.showInputDialog(centerPanel, "Motivo del rechazo:");
            if (reason == null) return;
        } else if (JOptionPane.showConfirmDialog(centerPanel, "¿Aceptar todos los cambios de la solicitud?",
                "Aceptar solicitud", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            new RectificationService().resolve(request.modification().id(), employee.getId(), accept, reason);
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
