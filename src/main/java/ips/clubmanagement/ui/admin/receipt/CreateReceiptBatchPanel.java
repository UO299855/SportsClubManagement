package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.SepaConfig;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.FileChooserUtil;


import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pantalla para seleccionar recibos pendientes y agruparlos en un lote de cobro.
 */
public class CreateReceiptBatchPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Agrupar recibos pendientes";
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));

    private final ReceiptBatchService service;
    private final Map<Integer, PendingReceipt> selected = new LinkedHashMap<>();

    private JPanel centerPanel;
    private JComboBox<MemberOption> memberCombo;
    private JComboBox<MonthOption> monthCombo;
    private JComboBox<CourseOption> courseCombo;
    private PendingTableModel tableModel;
    private JTable pendingTable;
    private JLabel selectedCountLabel;
    private JLabel totalLabel;
    private JLabel statusLabel;
    private JButton createButton;
    private JButton clearButton;
    private List<PendingReceipt> currentPending = List.of();
    private boolean updatingFilters;

    public CreateReceiptBatchPanel(HostPanel<Employee> parent) {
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

        centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel filtersPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        memberCombo = new JComboBox<>();
        monthCombo = new JComboBox<>();
        courseCombo = new JComboBox<>();

        filtersPanel.add(new JLabel("Socio:"));
        filtersPanel.add(memberCombo);
        filtersPanel.add(new JLabel("Mes (fecha de valor):"));
        filtersPanel.add(monthCombo);
        filtersPanel.add(new JLabel("Cursillo:"));
        filtersPanel.add(courseCombo);
        centerPanel.add(filtersPanel, BorderLayout.NORTH);

        tableModel = new PendingTableModel(selected.keySet(), this::toggleSelection);
        pendingTable = new JTable(tableModel);
        pendingTable.setFillsViewportHeight(true);
        pendingTable.setRowHeight(26);
        pendingTable.getColumnModel().getColumn(0).setMaxWidth(36);
        pendingTable.getColumnModel().getColumn(3)
                .setCellRenderer(new MultilineTableCellRenderer());

        JPanel pendingPanel = new JPanel(new BorderLayout(5, 5));
        pendingPanel.setBorder(BorderFactory.createTitledBorder("Recibos pendientes"));
        pendingPanel.add(new JScrollPane(pendingTable), BorderLayout.CENTER);

        JPanel selectionPanel = new JPanel();
        selectionPanel.setLayout(new BoxLayout(selectionPanel, BoxLayout.Y_AXIS));
        selectionPanel.setBorder(BorderFactory.createTitledBorder("Selección"));
        selectionPanel.setPreferredSize(new Dimension(250, 0));

        selectedCountLabel = new JLabel("Recibos seleccionados: 0");
        totalLabel = new JLabel("Importe total: 0,00 €");
        selectedCountLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);
        totalLabel.setAlignmentX(JLabel.LEFT_ALIGNMENT);

        JButton selectAllButton = new JButton("Seleccionar todo");
        selectAllButton.setAlignmentX(JButton.LEFT_ALIGNMENT);
        selectAllButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, selectAllButton.getPreferredSize().height));
        selectAllButton.addActionListener(event -> selectAll());

        clearButton = new JButton("Deseleccionar todo");
        clearButton.setAlignmentX(JButton.LEFT_ALIGNMENT);
        clearButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, clearButton.getPreferredSize().height));
        clearButton.addActionListener(event -> clearSelection());

        createButton = new JButton("Crear lote");
        createButton.setAlignmentX(JButton.LEFT_ALIGNMENT);
        createButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, createButton.getPreferredSize().height));
        createButton.addActionListener(event -> createBatch());

        selectionPanel.add(selectedCountLabel);
        selectionPanel.add(Box.createVerticalStrut(6));
        selectionPanel.add(totalLabel);
        selectionPanel.add(Box.createVerticalStrut(18));
        selectionPanel.add(selectAllButton);
        selectionPanel.add(Box.createVerticalStrut(8));
        selectionPanel.add(clearButton);
        selectionPanel.add(Box.createVerticalStrut(18));
        selectionPanel.add(createButton);
        selectionPanel.add(Box.createVerticalGlue());

        JPanel content = new JPanel(new BorderLayout(10, 10));
        content.add(pendingPanel, BorderLayout.CENTER);
        content.add(selectionPanel, BorderLayout.EAST);
        centerPanel.add(content, BorderLayout.CENTER);

        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        centerPanel.add(statusLabel, BorderLayout.SOUTH);

        memberCombo.addActionListener(event -> {
            if (!updatingFilters) loadPending();
        });
        monthCombo.addActionListener(event -> {
            if (!updatingFilters) loadPending();
        });
        courseCombo.addActionListener(event -> {
            if (!updatingFilters) loadPending();
        });

        updateSelectionPanel();
        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        try {
            loadFilterOptions();
            loadPending();
        } catch (RuntimeException exception) {
            statusLabel.setText("No se han podido cargar los recibos pendientes.");
        }
    }

    private void loadFilterOptions() {
        Integer selectedMemberId = getSelectedMemberId();
        YearMonth selectedMonth = getSelectedMonth();
        Integer selectedCourseId = getSelectedCourseId();

        updatingFilters = true;
        try {
            memberCombo.removeAllItems();
            monthCombo.removeAllItems();
            courseCombo.removeAllItems();

            memberCombo.addItem(new MemberOption(null, "Todos"));
            for (MemberOption member : service.findAllMembers()) {
                memberCombo.addItem(member);
            }

            monthCombo.addItem(new MonthOption(null, "Todos"));
            for (YearMonth month : service.findPendingMonths()) {
                monthCombo.addItem(new MonthOption(month, month.format(MONTH_FORMATTER)));
            }

            courseCombo.addItem(new CourseOption(null, "Todos"));
            for (CourseOption course : service.findAllCourses()) {
                courseCombo.addItem(course);
            }

            memberCombo.setSelectedItem(findMemberOption(selectedMemberId));
            monthCombo.setSelectedItem(findMonthOption(selectedMonth));
            courseCombo.setSelectedItem(findCourseOption(selectedCourseId));
        } finally {
            updatingFilters = false;
        }
    }

    private void loadPending() {
        if (updatingFilters) {
            return;
        }

        try {
            currentPending = service.findPendingReceipts(
                    getSelectedMemberId(),
                    getSelectedMonth(),
                    getSelectedCourseId());

            tableModel.setRows(currentPending);
            statusLabel.setText(currentPending.isEmpty()
                    ? "No hay recibos disponibles para agrupar."
                    : "Recibos pendientes: " + currentPending.size());
            updateSelectionPanel();
        } catch (RuntimeException exception) {
            currentPending = List.of();
            tableModel.setRows(currentPending);
            statusLabel.setText("No se han podido cargar los recibos pendientes.");
            updateSelectionPanel();
        }
    }

    private void toggleSelection(PendingReceipt pending) {
        if (selected.remove(pending.id()) == null) {
            selected.put(pending.id(), pending);
        }
        updateSelectionPanel();
    }

    private void selectAll() {
        for (PendingReceipt pending : currentPending) {
            selected.putIfAbsent(pending.id(), pending);
        }
        tableModel.fireTableDataChanged();
        updateSelectionPanel();
    }

    private void clearSelection() {
        selected.clear();
        tableModel.fireTableDataChanged();
        updateSelectionPanel();
    }

    private void updateSelectionPanel() {
        if (selectedCountLabel == null) {
            return;
        }

        double total = selected.values().stream()
                .mapToDouble(PendingReceipt::amount)
                .sum();
        selectedCountLabel.setText("Recibos seleccionados: " + selected.size());
        totalLabel.setText("Importe total: " + CURRENCY_FORMAT.format(total));
        createButton.setEnabled(!selected.isEmpty());
        clearButton.setEnabled(!selected.isEmpty());
    }

    private void createBatch() {
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    "No hay recibos seleccionados.",
                    "Crear lote",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            List<Integer> selectedIds = new ArrayList<>(selected.keySet());
            service.validateBatch(selectedIds);

            Path exportDirectory = FileChooserUtil.chooseDirectory(
                            hostPanel.getParentWindow(),
                            "Seleccionar carpeta para guardar el fichero SEPA",
                            SepaConfig.exportDirectory())
                    .orElse(null);
            if (exportDirectory == null) {
                return;
            }

            BatchDetails details = service.createBatch(selectedIds, exportDirectory);
            selected.clear();
            loadFilterOptions();
            loadPending();

            StringBuilder message = new StringBuilder();
            message.append("Lote ").append(details.id()).append(" creado correctamente.\n");
            message.append("Recibos incluidos: ").append(details.receiptCount()).append('\n');
            message.append("Importe total: ")
                    .append(CURRENCY_FORMAT.format(details.totalAmount())).append('\n');
            message.append(details.fileNames().size() == 1
                    ? "Fichero SEPA generado:\n"
                    : "Ficheros SEPA generados:\n");
            for (String fileName : details.fileNames()) {
                message.append(" - ").append(exportDirectory.resolve(fileName)).append('\n');
            }

            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    message.toString(),
                    "Lote creado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            statusLabel.setText("No se ha podido crear el lote.");
            JOptionPane.showMessageDialog(
                    hostPanel.getParentWindow(),
                    exception.getMessage(),
                    "Error al crear el lote",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private Integer getSelectedMemberId() {
        MemberOption option = (MemberOption) memberCombo.getSelectedItem();
        return option == null ? null : option.id();
    }

    private YearMonth getSelectedMonth() {
        MonthOption option = (MonthOption) monthCombo.getSelectedItem();
        return option == null ? null : option.value();
    }

    private Integer getSelectedCourseId() {
        CourseOption option = (CourseOption) courseCombo.getSelectedItem();
        return option == null ? null : option.id();
    }

    private MemberOption findMemberOption(Integer id) {
        for (int i = 0; i < memberCombo.getItemCount(); i++) {
            MemberOption option = memberCombo.getItemAt(i);
            if (Objects.equals(option.id(), id)) {
                return option;
            }
        }
        return memberCombo.getItemAt(0);
    }

    private MonthOption findMonthOption(YearMonth month) {
        for (int i = 0; i < monthCombo.getItemCount(); i++) {
            MonthOption option = monthCombo.getItemAt(i);
            if (Objects.equals(option.value(), month)) {
                return option;
            }
        }
        return monthCombo.getItemAt(0);
    }

    private CourseOption findCourseOption(Integer id) {
        for (int i = 0; i < courseCombo.getItemCount(); i++) {
            CourseOption option = courseCombo.getItemAt(i);
            if (Objects.equals(option.id(), id)) {
                return option;
            }
        }
        return courseCombo.getItemAt(0);
    }

    private record MonthOption(YearMonth value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class PendingTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "", "Nº recibo", "Cliente", "Concepto", "Importe"
        };

        private final java.util.Set<Integer> selectedIds;
        private final java.util.function.Consumer<PendingReceipt> onToggle;
        private List<PendingReceipt> rows = new ArrayList<>();

        private PendingTableModel(
                java.util.Set<Integer> selectedIds,
                java.util.function.Consumer<PendingReceipt> onToggle) {
            this.selectedIds = selectedIds;
            this.onToggle = onToggle;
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
            return columnIndex == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return columnIndex == 0;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PendingReceipt pending = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> selectedIds.contains(pending.id());
                case 1 -> String.valueOf(pending.id());
                case 2 -> pending.memberName();
                case 3 -> pending.concept();
                case 4 -> CURRENCY_FORMAT.format(pending.amount());
                default -> "";
            };
        }

        @Override
        public void setValueAt(Object value, int rowIndex, int columnIndex) {
            if (columnIndex == 0) {
                onToggle.accept(rows.get(rowIndex));
                fireTableCellUpdated(rowIndex, 0);
            }
        }

        private void setRows(List<PendingReceipt> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }
    }
}
