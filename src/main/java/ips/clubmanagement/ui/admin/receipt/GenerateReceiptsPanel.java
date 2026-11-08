package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;


import javax.swing.BorderFactory;
import javax.swing.JButton;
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
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

public class GenerateReceiptsPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Generar recibos";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));

    private final ReceiptService service;
    private final Map<String, PendingReceipt> selected;

    private JPanel centerPanel;
    private JComboBox<MemberOption> memberCombo;
    private JComboBox<MonthOption> monthCombo;
    private JComboBox<CourseOption> courseCombo;
    private JTable pendingTable;
    private PendingTableModel pendingTableModel;
    private JTable selectedTable;
    private SelectedTableModel selectedTableModel;
    private JButton selectAllButton;
    private JButton generateButton;
    private JLabel statusLabel;
    private boolean updatingFilters;

    public GenerateReceiptsPanel(HostPanel<Employee> parent) {
        super(parent);
        this.service = Factories.service.createReceiptService();
        this.selected = new LinkedHashMap<>();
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
        filtersPanel.add(new JLabel("Mes del recibo:"));
        filtersPanel.add(monthCombo);
        filtersPanel.add(new JLabel("Cursillo:"));
        filtersPanel.add(courseCombo);
        centerPanel.add(filtersPanel, BorderLayout.NORTH);

        pendingTableModel = new PendingTableModel();
        pendingTable = new JTable(pendingTableModel);
        pendingTable.setFillsViewportHeight(true);
        pendingTable.setRowHeight(26);
        pendingTable.getColumnModel().getColumn(1)
                .setCellRenderer(new MultilineTableCellRenderer());
        configureButtonColumn(pendingTable, 4, "Añadir", this::addToSelection);

        selectedTableModel = new SelectedTableModel();
        selectedTable = new JTable(selectedTableModel);
        selectedTable.setFillsViewportHeight(true);
        selectedTable.setRowHeight(26);
        selectedTable.getColumnModel().getColumn(1)
                .setCellRenderer(new MultilineTableCellRenderer());
        configureButtonColumn(selectedTable, 4, "Quitar", this::removeFromSelection);

        selectAllButton = new JButton("Seleccionar todo");
        selectAllButton.addActionListener(event -> selectAll());

        generateButton = new JButton("Generar seleccionados");
        generateButton.addActionListener(event -> generateSelected());

        JPanel pendingPanel = new JPanel(new BorderLayout(5, 5));
        pendingPanel.setBorder(BorderFactory.createTitledBorder("Recibos pendientes"));
        JPanel pendingHeader = new JPanel(new BorderLayout());
        pendingHeader.add(new JLabel("Conceptos pendientes de recibo"), BorderLayout.WEST);
        pendingHeader.add(selectAllButton, BorderLayout.EAST);
        pendingPanel.add(pendingHeader, BorderLayout.NORTH);
        pendingPanel.add(new JScrollPane(pendingTable), BorderLayout.CENTER);

        JPanel selectedPanel = new JPanel(new BorderLayout(5, 5));
        selectedPanel.setBorder(BorderFactory.createTitledBorder("Recibos seleccionados"));
        JPanel selectedHeader = new JPanel(new BorderLayout());
        selectedHeader.add(new JLabel("Se generarán al pulsar el botón"), BorderLayout.WEST);
        selectedHeader.add(generateButton, BorderLayout.EAST);
        selectedPanel.add(selectedHeader, BorderLayout.NORTH);
        selectedPanel.add(new JScrollPane(selectedTable), BorderLayout.CENTER);

        JPanel tablesPanel = new JPanel(new GridLayout(2, 1, 10, 10));
        tablesPanel.add(pendingPanel);
        tablesPanel.add(selectedPanel);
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

        pendingTableModel.addTableModelListener(event -> updateButtons());
        selectedTableModel.addTableModelListener(event -> updateButtons());

        updateButtons();
        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        try {
            loadFilterOptions();
            loadPendingTable();
            refreshSelectedTable();
        } catch (RuntimeException exception) {
            statusLabel.setText("No se han podido cargar los datos de recibos.");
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
            statusLabel.setText(visible.isEmpty()
                    ? "No hay recibos pendientes con los filtros seleccionados."
                    : "Recibos pendientes: " + visible.size());
            updateButtons();
        } catch (RuntimeException exception) {
            pendingTableModel.setRows(List.of());
            statusLabel.setText("No se han podido cargar los recibos pendientes.");
            updateButtons();
        }
    }

    private void refreshSelectedTable() {
        selectedTableModel.setRows(new ArrayList<>(selected.values()));
        updateButtons();
    }

    private void addToSelection(int row) {
        PendingReceipt pending = pendingTableModel.getPendingAt(row);
        if (pending == null) {
            return;
        }

        if (selected.putIfAbsent(pending.key(), pending) == null) {
            pendingTableModel.removeRow(row);
            refreshSelectedTable();
            statusLabel.setText("Recibo añadido a la selección.");
        }
        updateButtons();
    }

    private void removeFromSelection(int row) {
        PendingReceipt pending = selectedTableModel.getSelectedAt(row);
        if (pending == null) {
            return;
        }

        selected.remove(pending.key());
        refreshSelectedTable();
        loadPendingTable();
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
        refreshSelectedTable();
        statusLabel.setText("Todos los recibos del filtro se han añadido a la selección.");
        updateButtons();
    }

    private void generateSelected() {
        if (selected.isEmpty()) {
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No hay recibos seleccionados.",
                    "Aviso",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            List<PendingReceiptKey> keys = new ArrayList<>();
            for (PendingReceipt pending : selected.values()) {
                keys.add(new PendingReceiptKey(pending.memberId(), pending.valueDate()));
            }
            int generated = service.generateReceipts(keys);
            selected.clear();
            refreshSelectedTable();
            loadFilterOptions();
            loadPendingTable();

            JOptionPane.showMessageDialog(
                    centerPanel,
                    "Se han generado " + generated + " recibos correctamente.",
                    "Recibos generados",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (RuntimeException exception) {
            String detail = exception.getMessage() == null ? "" : "\n" + exception.getMessage();
            JOptionPane.showMessageDialog(
                    centerPanel,
                    "No se han podido generar los recibos." + detail,
                    "Error",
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

    private void updateButtons() {
        if (selectAllButton != null) {
            selectAllButton.setEnabled(pendingTableModel != null && pendingTableModel.getRowCount() > 0);
        }
        if (generateButton != null) {
            generateButton.setEnabled(!selected.isEmpty());
        }
    }

    private void configureButtonColumn(JTable table, int columnIndex, String label,
                                       Consumer<Integer> action) {
        TableColumn column = table.getColumnModel().getColumn(columnIndex);
        column.setCellRenderer(new ButtonRenderer(label));
        column.setPreferredWidth(90);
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

    private static final class SelectedTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Socio", "Concepto", "Fecha de valor", "Importe", "Quitar"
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
                case 4 -> "Quitar";
                default -> "";
            };
        }

        private PendingReceipt getSelectedAt(int row) {
            if (row < 0 || row >= rows.size()) return null;
            return rows.get(row);
        }

        private void setRows(List<PendingReceipt> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }
    }

    private static final class ButtonRenderer extends JButton implements TableCellRenderer {

        private ButtonRenderer(String label) {
            super(label);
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
