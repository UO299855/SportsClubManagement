package ips.clubmanagement.ui.admin.memberData;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.ui.contract.AbstractSectionPanel;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;

public class ModificationRequestsPanel extends AbstractTerminalScreen<Employee> {

    private JPanel centerPanel;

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
        JTable table = createTable(new String[]{"Socio", "DNI", "Fecha", "Estado"});
        requests.add(new JScrollPane(table), BorderLayout.CENTER);
        requests.add(new JLabel("La consulta de solicitudes aún no está disponible."), BorderLayout.SOUTH);
        centerPanel.add(requests, BorderLayout.CENTER);

        JPanel details = new JPanel(new BorderLayout(10, 10));
        details.setBorder(BorderFactory.createTitledBorder("Datos solicitados"));
        details.setPreferredSize(new Dimension(0, 160));
        details.add(new JScrollPane(createTable(new String[]{"Campo", "Valor actual", "Valor solicitado"})),
                BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(10, 10));
        bottom.add(details, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton accept = new JButton("Aceptar");
        JButton reject = new JButton("Rechazar");
        accept.setEnabled(false);
        reject.setEnabled(false);
        actions.add(accept);
        actions.add(reject);
        bottom.add(actions, BorderLayout.SOUTH);
        centerPanel.add(bottom, BorderLayout.SOUTH);
        return centerPanel;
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
