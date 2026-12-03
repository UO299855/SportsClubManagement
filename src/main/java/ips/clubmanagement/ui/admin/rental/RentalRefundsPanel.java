package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.rental.RentalRefund;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

public class RentalRefundsPanel extends AbstractTerminalScreen<Employee> {
    private final RentalService rentals = Factories.service.createRentalService();
    private JPanel panel;
    private JTable table;
    private DefaultTableModel model;
    private Employee employee;
    private List<RentalRefund> refunds = List.of();

    public RentalRefundsPanel(HostPanel<Employee> hostPanel) {
        super(hostPanel);
    }

    @Override
    public String getScreenTitle() {
        return "Devoluciones de alquileres";
    }

    @Override
    public JPanel getCenterPanel() {
        if (panel != null) {
            return panel;
        }
        panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(new JLabel("Devoluciones pendientes de autorización"), BorderLayout.NORTH);
        model = new DefaultTableModel(new String[]{"Nº alquiler", "Tercero", "Instalación", "Motivo", "Importe", "Fianza"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton approve = new JButton("Autorizar devolución");
        approve.addActionListener(event -> approveSelected());
        actions.add(approve);
        JButton back = new JButton("Volver");
        back.addActionListener(event -> hostPanel.backToParent());
        actions.add(back);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    @Override
    public void onShow(Employee selected) {
        employee = selected;
        getCenterPanel();
        refresh();
    }

    private void refresh() {
        try {
            refunds = rentals.findPendingRefunds();
            model.setRowCount(0);
            for (var refund : refunds) {
                String reason = refund.cancellationReason() == null ? "Inspección conforme"
                        : (refund.cancellationReason() == RentalCancellationReason.OBRA ? "Reparación #" : "Cursillo #")
                                + refund.cancellationReferenceId();
                model.addRow(new Object[]{refund.rentalId(), refund.externalCustomerName(), refund.facilityName(), reason,
                        RentalFormat.money(refund.usageAmount()), RentalFormat.money(refund.depositAmount())});
            }
        } catch (RuntimeException exception) {
            refunds = List.of();
            model.setRowCount(0);
            showError(exception);
        }
    }

    private void approveSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || employee == null || employee.getId() == null) {
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(), "Selecciona una devolución y un administrador.");
            return;
        }
        RentalRefund refund = refunds.get(table.convertRowIndexToModel(row));
        if (JOptionPane.showConfirmDialog(hostPanel.getParentWindow(),
                "¿Autorizar la devolución de " + RentalFormat.money(refund.usageAmount().add(refund.depositAmount())) + "?",
                getScreenTitle(), JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            rentals.approveRefund(refund.rentalId(), employee.getId());
            refresh();
        } catch (RuntimeException exception) {
            showError(exception);
        }
    }

    private void showError(RuntimeException exception) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), exception.getMessage(), getScreenTitle(),
                JOptionPane.ERROR_MESSAGE);
    }
}
