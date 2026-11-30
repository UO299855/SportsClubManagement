package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.DepositStatus;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class InspectRentalsPanel extends AbstractTerminalScreen<Employee> {

    private static final String TITLE = "Inspección de alquileres";

    private final RentalService rentals = Factories.service.createRentalService();
    private final ManageRentalsPanel listPanel;

    private JPanel centerPanel;
    private DefaultTableModel tableModel;
    private JTable table;
    private JCheckBox goodConditionCheck;
    private JButton inspectButton;
    private JLabel messageLabel;
    private Employee selectedEmployee;
    private List<FacilityRental> pending = List.of();

    public InspectRentalsPanel(HostPanel<Employee> hostPanel, ManageRentalsPanel listPanel) {
        super(hostPanel);
        this.listPanel = listPanel;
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

        centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JPanel header = new JPanel(new BorderLayout(0, 4));
        JLabel title = new JLabel("Alquileres pendientes de inspección");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        header.add(title, BorderLayout.NORTH);
        header.add(new JLabel("Selecciona un alquiler y marca si la instalación queda en buen estado."),
                BorderLayout.SOUTH);
        centerPanel.add(header, BorderLayout.NORTH);

        String[] columns = {"Nº", "Empresa / tercero", "Instalación", "Fecha", "Importe", "Fianza"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                inspectButton.setEnabled(table.getSelectedRow() >= 0);
            }
        });
        centerPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        centerPanel.add(buildBottomBar(), BorderLayout.SOUTH);
        return centerPanel;
    }

    private JPanel buildBottomBar() {
        JPanel bottom = new JPanel(new BorderLayout(10, 10));

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        goodConditionCheck = new JCheckBox("Instalaciones en buen estado", true);
        controls.add(goodConditionCheck);

        inspectButton = new JButton("Registrar inspección");
        inspectButton.setEnabled(false);
        inspectButton.addActionListener(e -> inspectSelected());
        controls.add(inspectButton);
        bottom.add(controls, BorderLayout.WEST);

        messageLabel = new JLabel(" ");
        bottom.add(messageLabel, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        JButton back = new JButton("Volver");
        back.addActionListener(e -> hostPanel.navigateTo(listPanel, null));
        buttons.add(back);
        bottom.add(buttons, BorderLayout.EAST);

        return bottom;
    }

    @Override
    public void onShow(Employee selected) {
        this.selectedEmployee = selected;
        getCenterPanel();
        loadPending();
    }

    private void loadPending() {
        try {
            pending = rentals.findPendingInspections();
            tableModel.setRowCount(0);
            for (FacilityRental rental : pending) {
                tableModel.addRow(new Object[]{
                        rental.id(),
                        rental.externalCustomerName(),
                        rental.facilityName(),
                        RentalFormat.date(rental.start()),
                        RentalFormat.money(rental.usagePrice()),
                        RentalFormat.money(rental.depositAmount())
                });
            }
            inspectButton.setEnabled(false);
            if (pending.isEmpty()) {
                messageLabel.setText("No hay alquileres pendientes de inspección.");
                goodConditionCheck.setEnabled(false);
            } else {
                messageLabel.setText(pending.size() + " alquiler(es) pendiente(s).");
                goodConditionCheck.setEnabled(true);
            }
        } catch (RuntimeException exception) {
            pending = List.of();
            tableModel.setRowCount(0);
            inspectButton.setEnabled(false);
            messageLabel.setText("No se han podido cargar los alquileres pendientes.");
            showError(exception);
        }
    }

    private void inspectSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= pending.size()) {
            return;
        }
        if (selectedEmployee == null || selectedEmployee.getId() == null) {
            showMessage("No hay un administrador identificado.");
            return;
        }

        FacilityRental rental = pending.get(row);
        boolean goodCondition = goodConditionCheck.isSelected();
        boolean charged = rental.depositStatus() == DepositStatus.CHARGED;
        String detail = goodCondition
                ? (charged ? "La devolución de la fianza quedará pendiente de autorización."
                           : "No se cobrará la fianza.")
                : (charged ? "Se retendrá la fianza de " : "Se cobrará la fianza de ")
                        + RentalFormat.money(rental.depositAmount()) + ".";
        int choice = JOptionPane.showConfirmDialog(hostPanel.getParentWindow(),
                "¿Registrar la inspección como "
                        + (goodCondition ? "BUEN ESTADO" : "MAL ESTADO") + "?\n" + detail,
                getScreenTitle(), JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            rentals.inspectRental(rental.id(), goodCondition, selectedEmployee.getId());
            JOptionPane.showMessageDialog(hostPanel.getParentWindow(),
                    "Inspección registrada.\n" + detail,
                    getScreenTitle(), JOptionPane.INFORMATION_MESSAGE);
            loadPending();
        } catch (RuntimeException exception) {
            showError(exception);
        }
    }

    private void showError(RuntimeException exception) {
        String message = exception.getMessage() == null
                ? "No se ha podido realizar la operación." : exception.getMessage();
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message,
                getScreenTitle(), JOptionPane.ERROR_MESSAGE);
    }

    private void showMessage(String message) {
        JOptionPane.showMessageDialog(hostPanel.getParentWindow(), message,
                getScreenTitle(), JOptionPane.WARNING_MESSAGE);
    }
}
