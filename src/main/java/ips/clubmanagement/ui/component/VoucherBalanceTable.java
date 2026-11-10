package ips.clubmanagement.ui.component;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;

import ips.clubmanagement.db.tdg.voucher.VoucherGateway.VoucherBalanceDto;

public class VoucherBalanceTable extends JPanel {

    private final DefaultTableModel model;
    private final JLabel summaryLabel;
    private final JLabel emptyLabel;

    public VoucherBalanceTable() {
        super(new BorderLayout(0, 12));

        setBorder(
                BorderFactory.createEmptyBorder(10, 15, 15, 15)
        );

        summaryLabel = new JLabel(
                "Selecciona un socio para consultar sus bonos."
        );

        summaryLabel.setFont(
                summaryLabel.getFont().deriveFont(Font.BOLD, 14f)
        );

        add(summaryLabel, BorderLayout.NORTH);

        model = new DefaultTableModel(new Object[] {
                "Bono #",
                "Tipo de instalación",
                "Bono",
                "Usos totales",
                "Consumidos",
                "Disponibles",
                "Estado",
                "Compra #"
        }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return switch (column) {
                    case 0, 3, 7 -> Integer.class;
                    case 4, 5 -> Long.class;
                    default -> String.class;
                };
            }
        };

        JTable table = new JTable(model);

        table.setRowHeight(28);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        table.getTableHeader().setReorderingAllowed(false);

        table.getColumnModel().getColumn(2).setPreferredWidth(190);
        table.getColumnModel().getColumn(1).setPreferredWidth(130);

        @SuppressWarnings("unchecked")
        TableRowSorter<DefaultTableModel> sorter =
                (TableRowSorter<DefaultTableModel>) table.getRowSorter();

        sorter.setSortsOnUpdates(true);

        add(new JScrollPane(table), BorderLayout.CENTER);

        emptyLabel = new JLabel("", SwingConstants.CENTER);
        add(emptyLabel, BorderLayout.SOUTH);
    }

    public void setVouchers(List<VoucherBalanceDto> vouchers) {

        model.setRowCount(0);

        long remaining = 0;
        long consumed = 0;
        int usable = 0;

        for (VoucherBalanceDto voucher : vouchers) {

            long available = voucher.remainingUses();

            remaining += available;
            consumed += voucher.usedUses();

            if (available > 0) {
                usable++;
            }

            model.addRow(new Object[] {
                    voucher.id(),
                    voucher.facilityType(),
                    voucher.typeName(),
                    voucher.includedUses(),
                    voucher.usedUses(),
                    available,
                    available > 0 ? "Disponible" : "Agotado",
                    voucher.purchaseId()
            });
        }

        summaryLabel.setText(
                "Bonos: " + vouchers.size()
                        + "    |    Con usos: " + usable
                        + "    |    Usos disponibles: " + remaining
                        + "    |    Usos consumidos: " + consumed
        );

        emptyLabel.setText(
                vouchers.isEmpty()
                        ? "Este socio todavía no tiene bonos comprados."
                        : "Los bonos no caducan. Cada reserva consume "
                        + "un uso por participante."
        );
    }

    public void clear() {

        model.setRowCount(0);

        summaryLabel.setText(
                "Selecciona un socio para consultar sus bonos."
        );

        emptyLabel.setText("");
    }
}
