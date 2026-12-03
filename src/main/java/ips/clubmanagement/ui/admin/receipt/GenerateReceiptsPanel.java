package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.GenerationResult;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReturnedReceipt;
import ips.clubmanagement.model.service.receipt.SepaConfig;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;
import ips.clubmanagement.ui.util.FileChooserUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Pantalla unificada para generar recibos normales y reemitir los recibos
 * devueltos por el banco. Al pulsar "Generar lote" se crean los recibos, el
 * lote y el fichero SEPA en una única operación.
 */
public class GenerateReceiptsPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Generar recibos";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));
    private static final Color REISSUE_BACKGROUND = new Color(255, 235, 235);
    private static final Color REISSUE_FOREGROUND = new Color(120, 30, 30);

    private final ReceiptService service;
    private final Map<String, PendingReceipt> selected = new LinkedHashMap<>();

    private JPanel centerPanel;
    private JComboBox<MemberOption> memberCombo;
    private JComboBox<MonthOption> monthCombo;
    private JComboBox<CourseOption> courseCombo;
    private JCheckBox includeIncorrientesCheck;
    private JTable pendingTable;
    private PendingTableModel pendingTableModel;
    private PreviewTable previewTable;
    private PreviewTableModel previewTableModel;
    private JButton selectAllButton;
    private JButton generateButton;
    private JLabel statusLabel;
    private List<ReturnedReceipt> returnedReceipts = List.of();
    private boolean updatingFilters;
    private boolean monthFilterInitialized;

    public GenerateReceiptsPanel(HostPanel<Employee> parent) {
        super(parent);
        this.service = Factories.service.createReceiptService();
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
        includeIncorrientesCheck = new JCheckBox("Reemitir todos los recibos devueltos (0)");

        filtersPanel.add(new JLabel("Socio:"));
        filtersPanel.add(memberCombo);
        filtersPanel.add(new JLabel("Mes del recibo:"));
        filtersPanel.add(monthCombo);
        filtersPanel.add(new JLabel("Cursillo:"));
        filtersPanel.add(courseCombo);
        filtersPanel.add(includeIncorrientesCheck);
        centerPanel.add(filtersPanel, BorderLayout.NORTH);

        pendingTableModel = new PendingTableModel();
        pendingTable = new JTable(pendingTableModel);
        pendingTable.setFillsViewportHeight(true);
        pendingTable.setRowHeight(26);
        pendingTable.getColumnModel().getColumn(1)
                .setCellRenderer(new MultilineTableCellRenderer());
        configureButtonColumn(pendingTable, 4, this::addToSelection);

        previewTableModel = new PreviewTableModel();
        previewTable = new PreviewTable(previewTableModel);
        previewTable.setFillsViewportHeight(true);
        previewTable.setRowHeight(28);
        previewTable.getColumnModel().getColumn(2)
                .setCellRenderer(new MultilineTableCellRenderer());
        configureButtonColumn(previewTable, 6, this::removePreviewRow);

        selectAllButton = new JButton("Seleccionar todo");
        selectAllButton.addActionListener(event -> selectAll());

        generateButton = new JButton("Generar lote");
        generateButton.addActionListener(event -> generateBatch());

        JPanel pendingPanel = new JPanel(new BorderLayout(5, 5));
        pendingPanel.setBorder(BorderFactory.createTitledBorder("Recibos pendientes"));
        JPanel pendingHeader = new JPanel(new BorderLayout());
        pendingHeader.add(new JLabel("Conceptos pendientes de recibo"), BorderLayout.WEST);
        pendingHeader.add(selectAllButton, BorderLayout.EAST);
        pendingPanel.add(pendingHeader, BorderLayout.NORTH);
        pendingPanel.add(new JScrollPane(pendingTable), BorderLayout.CENTER);

        JPanel previewPanel = new JPanel(new BorderLayout(5, 5));
        previewPanel.setBorder(BorderFactory.createTitledBorder(
                "Recibos seleccionados y reemisiones"));
        JPanel previewHeader = new JPanel(new BorderLayout());
        previewHeader.add(new JLabel("Se generarán al pulsar \"Generar lote\""), BorderLayout.WEST);
        previewHeader.add(generateButton, BorderLayout.EAST);
        previewPanel.add(previewHeader, BorderLayout.NORTH);
        previewPanel.add(new JScrollPane(previewTable), BorderLayout.CENTER);

        JPanel tablesPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        tablesPanel.add(pendingPanel);
        tablesPanel.add(previewPanel);
        centerPanel.add(tablesPanel, BorderLayout.CENTER);

        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        centerPanel.add(statusLabel, BorderLayout.SOUTH);

        memberCombo.addActionListener(event -> {
            if (!updatingFilters) loadPendingTable();
        });
        monthCombo.addActionListener(event -> {
            if (!updatingFilters) loadPendingTable();
        });
        courseCombo.addActionListener(event -> {
            if (!updatingFilters) loadPendingTable();
        });
        includeIncorrientesCheck.addActionListener(event -> {
            refreshPreviewTable();
            updateButtons();
            updateStatus();
        });

        pendingTableModel.addTableModelListener(event -> updateButtons());
        previewTableModel.addTableModelListener(event -> updateButtons());

        updateButtons();
        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        try {
            loadFilterOptions();
            loadPendingTable();
            loadReturnedReceipts();
            refreshPreviewTable();
            updateStatus();
        } catch (RuntimeException exception) {
            statusLabel.setText("No se han podido cargar los datos de recibos.");
        }
    }

    private void loadFilterOptions() {
        Integer selectedMemberId = getSelectedMemberId();
        YearMonth selectedMonth = getSelectedMonth();
        Integer selectedCourseId = getSelectedCourseId();
        if (!monthFilterInitialized) {
            selectedMonth = YearMonth.now();
            monthFilterInitialized = true;
        }

        updatingFilters = true;
        try {
            memberCombo.removeAllItems();
            monthCombo.removeAllItems();
            courseCombo.removeAllItems();

            memberCombo.addItem(new MemberOption(null, "Todos"));
            for (MemberOption member : service.findAllMembers()) {
                memberCombo.addItem(member);
            }

            List<YearMonth> months = new ArrayList<>(service.findPendingMonths());
            if (!months.contains(YearMonth.now())) {
                months.add(YearMonth.now());
            }
            if (selectedMonth != null && !months.contains(selectedMonth)) {
                months.add(selectedMonth);
            }
            months.sort(Comparator.reverseOrder());

            monthCombo.addItem(new MonthOption(null, "Todos"));
            for (YearMonth month : months) {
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

    private void loadPendingTable() {
        if (updatingFilters) {
            return;
        }

        try {
            List<PendingReceipt> pending = service.findPendingReceipts(
                    getSelectedMemberId(),
                    getSelectedMonth(),
                    getSelectedCourseId());

            List<PendingReceipt> visible = new ArrayList<>();
            for (PendingReceipt receipt : pending) {
                if (!selected.containsKey(receipt.key())) {
                    visible.add(receipt);
                }
            }

            pendingTableModel.setRows(visible);
            updateStatus();
            updateButtons();
        } catch (RuntimeException exception) {
            pendingTableModel.setRows(List.of());
            statusLabel.setText("No se han podido cargar los recibos pendientes.");
            updateButtons();
        }
    }

    private void loadReturnedReceipts() {
        try {
            returnedReceipts = service.findReturnedReceipts();
        } catch (RuntimeException exception) {
            returnedReceipts = List.of();
            statusLabel.setText("No se han podido cargar los recibos devueltos.");
        }
        includeIncorrientesCheck.setText(
                "Reemitir todos los recibos devueltos (" + returnedReceipts.size() + ")");
    }

    private void refreshPreviewTable() {
        if (previewTableModel == null) {
            return;
        }

        List<PreviewItem> rows = new ArrayList<>();
        for (PendingReceipt pending : selected.values()) {
            rows.add(PreviewItem.normal(pending));
        }
        if (includeIncorrientesCheck.isSelected()) {
            for (ReturnedReceipt returned : returnedReceipts) {
                rows.add(PreviewItem.reissue(returned));
            }
        }

        rows.sort(Comparator
                .comparing(PreviewItem::type)
                .thenComparing(PreviewItem::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PreviewItem::valueDate)
                .thenComparingInt(PreviewItem::claimCount));
        previewTableModel.setRows(rows);
        updateButtons();
    }

    private void addToSelection(int row) {
        PendingReceipt pending = pendingTableModel.getPendingAt(row);
        if (pending == null) {
            return;
        }

        if (selected.putIfAbsent(pending.key(), pending) == null) {
            pendingTableModel.removeRow(row);
            refreshPreviewTable();
            updateStatus();
            statusLabel.setText("Recibo añadido a la selección.");
        }
        updateButtons();
    }

    private void removePreviewRow(int row) {
        PreviewItem item = previewTableModel.getItemAt(row);
        if (item == null || item.returned() != null) {
            return;
        }

        selected.remove(item.key());
        refreshPreviewTable();
        loadPendingTable();
        updateStatus();
        statusLabel.setText("Recibo devuelto a pendientes.");
    }

    private void selectAll() {
        if (pendingTableModel.getRowCount() == 0) {
            return;
        }

        List<PendingReceipt> rows = pendingTableModel.getRows();
        for (PendingReceipt pending : rows) {
            selected.putIfAbsent(pending.key(), pending);
        }
        pendingTableModel.setRows(List.of());
        refreshPreviewTable();
        updateStatus();
        statusLabel.setText("Todos los recibos del filtro se han añadido a la selección.");
        updateButtons();
    }

    private void generateBatch() {
        boolean include = includeIncorrientesCheck.isSelected();
        if (include) {
            loadReturnedReceipts();
            refreshPreviewTable();
        }

        if (selected.isEmpty() && !include) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No hay recibos seleccionados.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (include && selected.isEmpty() && returnedReceipts.isEmpty()) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No hay recibos seleccionados ni recibos devueltos que reemitir. "
                            + "No se generará ningún recibo.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (include && !selected.isEmpty() && returnedReceipts.isEmpty()) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No hay recibos devueltos por el banco. "
                            + "Se generarán únicamente los recibos normales seleccionados.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
        }

        Path exportDirectory = FileChooserUtil.chooseDirectory(
                        hostPanel.getParentWindow(),
                        "Seleccionar carpeta para guardar el fichero SEPA",
                        SepaConfig.exportDirectory())
                .orElse(null);
        if (exportDirectory == null) {
            return;
        }

        try {
            List<PendingReceiptKey> keys = new ArrayList<>();
            for (PendingReceipt pending : selected.values()) {
                keys.add(new PendingReceiptKey(pending.memberId(), pending.valueDate()));
            }

            GenerationResult result = service.generateAndIssueBatch(
                    keys, include, exportDirectory);

            selected.clear();
            loadFilterOptions();
            loadPendingTable();
            loadReturnedReceipts();
            refreshPreviewTable();
            updateStatus();

            StringBuilder message = new StringBuilder();
            message.append("Lote ").append(result.batchId()).append(" creado correctamente.\n");
            message.append("Recibos normales: ").append(result.normalCount()).append('\n');
            message.append("Reemisiones: ").append(result.incorrienteCount()).append('\n');
            message.append("Importe total: ")
                    .append(CURRENCY_FORMAT.format(result.totalAmount())).append('\n');
            message.append("Fichero SEPA generado:\n");
            for (String fileName : result.fileNames()) {
                message.append(" - ").append(exportDirectory.resolve(fileName)).append('\n');
            }

            JOptionPane.showMessageDialog(
                    centerPanel,
                    message.toString(),
                    "Lote generado",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            String detail = exception.getMessage() == null ? "" : "\n" + exception.getMessage();
            statusLabel.setText("No se ha podido generar el lote.");
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No se ha podido generar el lote." + detail,
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateStatus() {
        if (statusLabel == null || pendingTableModel == null) {
            return;
        }
        statusLabel.setText("Pendientes: " + pendingTableModel.getRowCount()
                + " · Seleccionados: " + selected.size()
                + " · Devoluciones: " + returnedReceipts.size());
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

    private void updateButtons() {
        if (selectAllButton != null) {
            selectAllButton.setEnabled(
                    pendingTableModel != null && pendingTableModel.getRowCount() > 0);
        }
        if (generateButton != null) {
            generateButton.setEnabled(!selected.isEmpty()
                    || (includeIncorrientesCheck != null
                    && includeIncorrientesCheck.isSelected()));
        }
    }

    private void configureButtonColumn(JTable table, int columnIndex, Consumer<Integer> action) {
        TableColumn column = table.getColumnModel().getColumn(columnIndex);
        column.setCellRenderer(new ButtonRenderer());
        column.setPreferredWidth(100);
        column.setMaxWidth(110);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent event) {
                if (!SwingUtilities.isLeftMouseButton(event) || event.getClickCount() != 1) {
                    return;
                }
                int row = table.rowAtPoint(event.getPoint());
                int clickedColumn = table.columnAtPoint(event.getPoint());
                if (row >= 0 && clickedColumn == columnIndex) {
                    SwingUtilities.invokeLater(() -> action.accept(row));
                }
            }
        });
    }

    private record MonthOption(YearMonth value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record PreviewItem(
            String type,
            Integer memberId,
            String memberName,
            String concept,
            java.time.LocalDate valueDate,
            double amount,
            int claimCount,
            String key,
            ReturnedReceipt returned
    ) {
        private static PreviewItem normal(PendingReceipt pending) {
            return new PreviewItem(
                    "Normal",
                    pending.memberId(),
                    pending.memberName(),
                    pending.concept(),
                    pending.valueDate(),
                    pending.amount(),
                    0,
                    pending.key(),
                    null
            );
        }

        private static PreviewItem reissue(ReturnedReceipt returned) {
            return new PreviewItem(
                    "Reemisión",
                    returned.memberId(),
                    returned.memberName(),
                    returned.concept(),
                    returned.valueDate(),
                    returned.newAmount(),
                    returned.claimCount(),
                    "returned:" + returned.id(),
                    returned
            );
        }
    }

    private static final class PendingTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Socio", "Concepto", "Fecha de valor", "Importe", "Añadir"
        };

        private List<PendingReceipt> rows = new ArrayList<>();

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
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PendingReceipt pending = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> pending.memberName();
                case 1 -> pending.concept();
                case 2 -> pending.valueDate().format(DATE_FORMATTER);
                case 3 -> CURRENCY_FORMAT.format(pending.amount());
                case 4 -> "Añadir";
                default -> "";
            };
        }

        private PendingReceipt getPendingAt(int row) {
            if (row < 0 || row >= rows.size()) return null;
            return rows.get(row);
        }

        private List<PendingReceipt> getRows() {
            return new ArrayList<>(rows);
        }

        private void setRows(List<PendingReceipt> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }

        private void removeRow(int row) {
            if (row < 0 || row >= rows.size()) return;
            rows.remove(row);
            fireTableRowsDeleted(row, row);
        }
    }

    private static final class PreviewTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Tipo", "Socio", "Concepto", "Fecha de valor", "Importe",
                "Nº reclamación", "Acción"
        };

        private List<PreviewItem> rows = new ArrayList<>();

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
        public boolean isCellEditable(int rowIndex, int columnIndex) {
            return false;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            PreviewItem item = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> item.type();
                case 1 -> item.memberName();
                case 2 -> item.concept();
                case 3 -> item.valueDate().format(DATE_FORMATTER);
                case 4 -> CURRENCY_FORMAT.format(item.amount());
                case 5 -> String.valueOf(item.claimCount());
                case 6 -> item.returned() == null ? "Quitar" : "Automática";
                default -> "";
            };
        }

        private PreviewItem getItemAt(int row) {
            if (row < 0 || row >= rows.size()) return null;
            return rows.get(row);
        }

        private void setRows(List<PreviewItem> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }
    }

    private static final class PreviewTable extends JTable {

        private final PreviewTableModel model;

        private PreviewTable(PreviewTableModel model) {
            super(model);
            this.model = model;
        }

        @Override
        public Component prepareRenderer(TableCellRenderer renderer, int row, int column) {
            Component component = super.prepareRenderer(renderer, row, column);
            if (!isRowSelected(row)) {
                PreviewItem item = model.getItemAt(row);
                if (item != null && item.returned() != null) {
                    component.setBackground(REISSUE_BACKGROUND);
                    component.setForeground(REISSUE_FOREGROUND);
                } else {
                    component.setBackground(getBackground());
                    component.setForeground(getForeground());
                }
            }
            return component;
        }
    }

    private static final class ButtonRenderer extends JButton implements TableCellRenderer {

        private ButtonRenderer() {
            setOpaque(true);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus,
                                                       int row, int column) {
            setText(value == null ? "" : value.toString());
            return this;
        }
    }
}
