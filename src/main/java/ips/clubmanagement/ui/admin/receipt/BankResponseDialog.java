package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchReceipt;

import javax.swing.BorderFactory;
import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.WindowConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Window;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/**
 * Diálogo para elegir manualmente qué recibos devuelve el banco en la
 * simulación de su respuesta.
 */
public class BankResponseDialog extends JDialog {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));

    private final ReturnTableModel tableModel;
    private Map<Integer, ReturnReason> result;

    public BankResponseDialog(Window owner, BatchDetails details) {
        super(owner, "Simular respuesta del banco - Lote " + details.id(),
                ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);

        tableModel = new ReturnTableModel(details.receipts());
        JTable table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);
        table.getColumnModel().getColumn(ReturnTableModel.REASON_COLUMN)
                .setCellEditor(new DefaultCellEditor(new JComboBox<>(ReturnReason.values())));

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        content.add(new JLabel("Marca los recibos que el banco devuelve y elige el motivo."),
                BorderLayout.NORTH);
        content.add(new JScrollPane(table), BorderLayout.CENTER);

        JButton randomButton = new JButton("Aleatorio");
        randomButton.addActionListener(event -> tableModel.selectRandom());

        JButton simulateButton = new JButton("Simular respuesta");
        simulateButton.addActionListener(event -> simulate());

        JButton cancelButton = new JButton("Cancelar");
        cancelButton.addActionListener(event -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(randomButton);
        buttons.add(cancelButton);
        buttons.add(simulateButton);

        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        setPreferredSize(new Dimension(1100, 450));
        pack();
        setLocationRelativeTo(owner);
    }

    public Optional<Map<Integer, ReturnReason>> showDialog() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "No hay recibos emitidos para simular.",
                    "Sin recibos",
                    JOptionPane.WARNING_MESSAGE);
            return Optional.empty();
        }

        setVisible(true);
        return Optional.ofNullable(result);
    }

    private void simulate() {
        Map<Integer, ReturnReason> returns = tableModel.selectedReturns();
        if (returns.isEmpty()) {
            int option = JOptionPane.showConfirmDialog(
                    this,
                    "No has seleccionado ningún recibo. Se marcarán todos como aceptados. ¿Continuar?",
                    "Sin devoluciones",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE);
            if (option != JOptionPane.YES_OPTION) {
                return;
            }
        }

        result = returns;
        dispose();
    }

    private static final class ReturnTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Recibo", "Cliente", "Tipo", "Nº reclamación", "Importe",
                "Fecha valor", "Fecha emisión", "Devuelto", "Motivo"
        };
        private static final int RETURNED_COLUMN = 7;
        private static final int REASON_COLUMN = 8;

        private final List<ReturnRow> rows = new ArrayList<>();

        private ReturnTableModel(List<BatchReceipt> receipts) {
            for (BatchReceipt receipt : receipts) {
                if (receipt.status() == ReceiptStatus.ISSUED) {
                    rows.add(new ReturnRow(receipt));
                }
            }
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int columnIndex) {
            return switch (columnIndex) {
                case RETURNED_COLUMN -> Boolean.class;
                case REASON_COLUMN -> ReturnReason.class;
                default -> String.class;
            };
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == RETURNED_COLUMN || columnIndex == REASON_COLUMN;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            ReturnRow row = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> String.valueOf(row.receipt.id());
                case 1 -> row.receipt.memberName();
                case 2 -> row.receipt.claimCount() > 0 ? "Reemisión" : "Normal";
                case 3 -> String.valueOf(row.receipt.claimCount());
                case 4 -> CURRENCY_FORMAT.format(row.receipt.amount());
                case 5 -> row.receipt.valueDate().format(DATE_FORMATTER);
                case 6 -> row.receipt.emissionDate().format(DATE_FORMATTER);
                case RETURNED_COLUMN -> row.returned;
                case REASON_COLUMN -> row.reason;
                default -> "";
            };
        }

        @Override
        public void setValueAt(Object value, int rowIndex, int columnIndex) {
            ReturnRow row = rows.get(rowIndex);
            if (columnIndex == RETURNED_COLUMN) {
                row.returned = Boolean.TRUE.equals(value);
            } else if (columnIndex == REASON_COLUMN && value instanceof ReturnReason reason) {
                row.reason = reason;
            }
            fireTableCellUpdated(rowIndex, columnIndex);
        }

        private Map<Integer, ReturnReason> selectedReturns() {
            Map<Integer, ReturnReason> returns = new LinkedHashMap<>();
            for (ReturnRow row : rows) {
                if (row.returned) {
                    returns.put(row.receipt.id(), row.reason);
                }
            }
            return returns;
        }

        private void selectRandom() {
            Random random = new Random();
            ReturnReason[] reasons = ReturnReason.values();
            boolean anySelected = false;
            for (ReturnRow row : rows) {
                row.returned = random.nextInt(100) < 30;
                if (row.returned) {
                    row.reason = reasons[random.nextInt(reasons.length)];
                    anySelected = true;
                }
            }
            if (!anySelected && !rows.isEmpty()) {
                ReturnRow chosen = rows.get(random.nextInt(rows.size()));
                chosen.returned = true;
                chosen.reason = reasons[random.nextInt(reasons.length)];
            }
            fireTableDataChanged();
        }
    }

    private static final class ReturnRow {
        private final BatchReceipt receipt;
        private boolean returned;
        private ReturnReason reason = ReturnReason.INSUFFICIENT_FUNDS;

        private ReturnRow(BatchReceipt receipt) {
            this.receipt = receipt;
        }
    }
}
