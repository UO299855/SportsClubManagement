package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.receipt.BankResponseFileGenerator;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankResponseDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankReturn;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchSummary;
import ips.clubmanagement.model.service.receipt.SepaConfig;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.FileChooserUtil;


import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Pantalla de consulta de lotes de cobro y de los recibos que contiene cada uno.
 */
public class ConsultReceiptBatchesPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Lotes de cobro generados";
    private static final String LIST_CARD = "LIST";
    private static final String DETAIL_CARD = "DETAIL";
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));

    private final ReceiptBatchService service;

    private JPanel centerPanel;
    private CardLayout cardLayout;
    private JPanel cards;
    private BatchTableModel batchTableModel;
    private JTable batchTable;
    private JButton detailButton;
    private JLabel statusLabel;
    private JLabel detailTitleLabel;
    private JLabel detailDateLabel;
    private JLabel detailCountLabel;
    private JLabel detailTotalLabel;
    private JLabel detailResponseLabel;
    private JButton simulateButton;
    private BatchReceiptTableModel detailTableModel;
    private BatchDetails currentDetails;

    public ConsultReceiptBatchesPanel(HostPanel<Employee> parent) {
        super(parent);
        this.service = Factories.service.createReceiptBatchService();
    }

    @Override
    public String getScreenTitle() {
        return SCREEN_TITLE;
    }

    @Override
    public JPanel getCenterPanel() {
        if (centerPanel != null) {
            return centerPanel;
        }

        centerPanel = new JPanel(new BorderLayout());
        cardLayout = new CardLayout();
        cards = new JPanel(cardLayout);
        cards.add(createListView(), LIST_CARD);
        cards.add(createDetailView(), DETAIL_CARD);
        centerPanel.add(cards, BorderLayout.CENTER);
        return centerPanel;
    }

    private JPanel createListView() {
        JPanel view = new JPanel(new BorderLayout(10, 10));
        view.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        batchTableModel = new BatchTableModel();
        batchTable = new JTable(batchTableModel);
        batchTable.setFillsViewportHeight(true);
        batchTable.setRowHeight(26);
        batchTable.getSelectionModel().addListSelectionListener(event -> updateDetailButton());
        batchTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) {
                    openSelectedBatch();
                }
            }
        });
        view.add(new JScrollPane(batchTable), BorderLayout.CENTER);

        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);

        detailButton = new JButton("Ver detalle");
        detailButton.setEnabled(false);
        detailButton.addActionListener(event -> openSelectedBatch());

        JButton refreshButton = new JButton("Actualizar");
        refreshButton.addActionListener(event -> loadBatches());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.add(refreshButton);
        buttons.add(detailButton);

        JPanel south = new JPanel(new BorderLayout());
        south.add(statusLabel, BorderLayout.WEST);
        south.add(buttons, BorderLayout.EAST);
        view.add(south, BorderLayout.SOUTH);

        return view;
    }

    private JPanel createDetailView() {
        JPanel view = new JPanel(new BorderLayout(10, 10));
        view.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        detailTitleLabel = new JLabel(" ");
        detailTitleLabel.setFont(detailTitleLabel.getFont().deriveFont(
                detailTitleLabel.getFont().getStyle() | java.awt.Font.BOLD,
                16f));
        detailDateLabel = new JLabel(" ");
        detailCountLabel = new JLabel(" ");
        detailTotalLabel = new JLabel(" ");
        detailResponseLabel = new JLabel(" ");

        JPanel info = new JPanel(new GridLayout(0, 1, 2, 2));
        info.add(detailTitleLabel);
        info.add(detailDateLabel);
        info.add(detailCountLabel);
        info.add(detailTotalLabel);
        info.add(detailResponseLabel);

        JButton backButton = new JButton("Volver a lotes");
        backButton.addActionListener(event -> backToList());

        simulateButton = new JButton("Simular respuesta del banco");
        simulateButton.setEnabled(false);
        simulateButton.addActionListener(event -> simulateBankResponse());

        JPanel headerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        headerButtons.add(simulateButton);
        headerButtons.add(backButton);

        JPanel header = new JPanel(new BorderLayout());
        header.add(info, BorderLayout.WEST);
        header.add(headerButtons, BorderLayout.EAST);
        view.add(header, BorderLayout.NORTH);

        detailTableModel = new BatchReceiptTableModel();
        JTable detailTable = new JTable(detailTableModel);
        detailTable.setFillsViewportHeight(true);
        detailTable.setRowHeight(26);
        detailTable.getColumnModel().getColumn(2)
                .setCellRenderer(new MultilineTableCellRenderer());
        view.add(new JScrollPane(detailTable), BorderLayout.CENTER);

        return view;
    }

    @Override
    public void onShow(Employee employee) {
        loadBatches();
        cardLayout.show(cards, LIST_CARD);
    }

    private void loadBatches() {
        try {
            List<BatchSummary> batches = service.findAllBatches();
            batchTableModel.setRows(batches);
            statusLabel.setText(batches.isEmpty()
                    ? "No hay lotes de cobro registrados."
                    : "Lotes registrados: " + batches.size());
            updateDetailButton();
        } catch (RuntimeException exception) {
            batchTableModel.setRows(List.of());
            statusLabel.setText("No se han podido cargar los lotes de cobro.");
            updateDetailButton();
        }
    }

    private void updateDetailButton() {
        if (detailButton != null && batchTable != null) {
            detailButton.setEnabled(batchTable.getSelectedRow() >= 0);
        }
    }

    private void openSelectedBatch() {
        int row = batchTable.getSelectedRow();
        if (row < 0) {
            return;
        }

        BatchSummary summary = batchTableModel.getAt(row);
        try {
            BatchDetails details = service.findBatch(summary.id());
            showDetails(details);
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    exception.getMessage(),
                    "Error al abrir el lote",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showDetails(BatchDetails details) {
        currentDetails = details;
        var inactiveMembers = new ips.clubmanagement.model.service.member.DataDeletionService()
                .findAnonymizedMemberIds();
        var visibleReceipts = details.receipts().stream()
                .filter(receipt -> !inactiveMembers.contains(receipt.memberId())).toList();
        detailTitleLabel.setText("Lote " + details.id());
        detailDateLabel.setText("Fecha de creación: "
                + details.createdAt().format(DATE_TIME_FORMATTER));
        detailCountLabel.setText("Nº de recibos: " + details.receiptCount());
        detailTotalLabel.setText("Importe total: "
                + CURRENCY_FORMAT.format(details.totalAmount()));
        detailResponseLabel.setText(details.bankResponseFileName() == null
                ? "Respuesta del banco: no simulada"
                : "Respuesta del banco: " + details.bankResponseFileName());
        simulateButton.setEnabled(details.bankResponseFileName() == null
                && !details.receipts().isEmpty()
                && visibleReceipts.size() == details.receipts().size()
                && details.receipts().stream()
                        .allMatch(receipt -> receipt.status() == ReceiptStatus.ISSUED));
        detailTableModel.setRows(visibleReceipts);
        cardLayout.show(cards, DETAIL_CARD);
    }

    private void simulateBankResponse() {
        if (currentDetails == null) {
            return;
        }

        BankResponseDialog dialog = new BankResponseDialog(
                hostPanel.getParentWindow(), currentDetails);
        Optional<Map<Integer, ReturnReason>> selection = dialog.showDialog();
        if (selection.isEmpty()) {
            return;
        }

        try {
            service.validateBankResponse(currentDetails.id(), selection.get());

            Path exportDirectory = FileChooserUtil.chooseDirectory(
                            hostPanel.getParentWindow(),
                            "Seleccionar carpeta para guardar la respuesta del banco",
                            SepaConfig.exportDirectory())
                    .orElse(null);
            if (exportDirectory == null) {
                return;
            }

            Path responseFile = exportDirectory.resolve(
                    BankResponseFileGenerator.fileName(currentDetails.id()));
            if (Files.exists(responseFile)
                    && JOptionPane.showConfirmDialog(
                            hostPanel.getParentWindow(),
                            "El fichero " + responseFile.getFileName()
                                    + " ya existe en la carpeta seleccionada.\n¿Desea sobrescribirlo?",
                            "Sobrescribir fichero",
                            JOptionPane.YES_NO_OPTION,
                            JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
                return;
            }

            BankResponseDetails response = service.simulateBankResponse(
                    currentDetails.id(), selection.get(), exportDirectory);

            StringBuilder message = new StringBuilder();
            message.append("Respuesta del banco simulada correctamente.\n");
            message.append("Fichero: ").append(responseFile).append('\n');
            message.append("Recibos devueltos: ").append(response.returns().size()).append('\n');
            for (BankReturn returned : response.returns()) {
                message.append(" - Recibo ").append(returned.receiptId())
                        .append(": ").append(returned.reason())
                        .append(" (").append(returned.reasonCode()).append(")\n");
            }

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    message.toString(),
                    "Respuesta del banco",
                    JOptionPane.INFORMATION_MESSAGE);

            showDetails(service.findBatch(currentDetails.id()));
        } catch (RuntimeException exception) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    exception.getMessage(),
                    "Error al simular la respuesta",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void backToList() {
        loadBatches();
        cardLayout.show(cards, LIST_CARD);
    }

    private static String statusDisplayName(ReceiptStatus status) {
        return switch (status) {
            case ISSUED -> "Emitido";
            case ACCEPTED -> "Aceptado";
            case RETURNED -> "Devuelto";
            case RECLAMADO -> "Reclamado";
        };
    }

    private static final class BatchTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Lote", "Fecha creación", "Nº recibos", "Importe"
        };

        private List<BatchSummary> rows = new ArrayList<>();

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
            return String.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            BatchSummary batch = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> String.valueOf(batch.id());
                case 1 -> batch.createdAt().format(DATE_TIME_FORMATTER);
                case 2 -> String.valueOf(batch.receiptCount());
                case 3 -> CURRENCY_FORMAT.format(batch.totalAmount());
                default -> "";
            };
        }

        private void setRows(List<BatchSummary> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }

        private BatchSummary getAt(int row) {
            return rows.get(row);
        }
    }

    private static final class BatchReceiptTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Nº recibo", "Cliente", "Concepto", "Importe", "Tipo",
                "Nº reclamación", "Estado", "Fichero"
        };

        private List<BatchReceipt> rows = new ArrayList<>();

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
            return String.class;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            BatchReceipt receipt = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> String.valueOf(receipt.id());
                case 1 -> receipt.memberName();
                case 2 -> receipt.concept();
                case 3 -> CURRENCY_FORMAT.format(receipt.amount());
                case 4 -> receipt.claimCount() > 0 ? "Reemisión" : "Normal";
                case 5 -> String.valueOf(receipt.claimCount());
                case 6 -> statusDisplayName(receipt.status());
                case 7 -> receipt.fileName() == null ? "" : receipt.fileName();
                default -> "";
            };
        }

        private void setRows(List<BatchReceipt> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }
    }
}
