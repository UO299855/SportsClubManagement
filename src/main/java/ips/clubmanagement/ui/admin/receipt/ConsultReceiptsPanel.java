package ips.clubmanagement.ui.admin.receipt;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReceiptView;
import ips.clubmanagement.ui.contract.AbstractTerminalScreen;
import ips.clubmanagement.ui.contract.HostPanel;


import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.text.NumberFormat;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class ConsultReceiptsPanel extends AbstractTerminalScreen<Employee> {

    private static final String SCREEN_TITLE = "Consultar recibos";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final NumberFormat CURRENCY_FORMAT = NumberFormat.getCurrencyInstance(
            Locale.forLanguageTag("es-ES"));

    private final ReceiptService service;

    private JPanel centerPanel;
    private JComboBox<MemberOption> memberCombo;
    private JComboBox<MonthOption> monthCombo;
    private JComboBox<CourseOption> courseCombo;
    private JComboBox<StatusOption> statusCombo;
    private ReceiptsTableModel tableModel;
    private JLabel statusLabel;
    private boolean updatingFilters;

    public ConsultReceiptsPanel(HostPanel<Employee> parent) {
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
        statusCombo = new JComboBox<>();

        filtersPanel.add(new JLabel("Socio:"));
        filtersPanel.add(memberCombo);
        filtersPanel.add(new JLabel("Mes (fecha de valor):"));
        filtersPanel.add(monthCombo);
        filtersPanel.add(new JLabel("Cursillo:"));
        filtersPanel.add(courseCombo);
        filtersPanel.add(new JLabel("Estado:"));
        filtersPanel.add(statusCombo);
        centerPanel.add(filtersPanel, BorderLayout.NORTH);

        tableModel = new ReceiptsTableModel();
        JTable receiptsTable = new JTable(tableModel);
        receiptsTable.setFillsViewportHeight(true);
        receiptsTable.setRowHeight(24);
        receiptsTable.getColumnModel().getColumn(2)
                .setCellRenderer(new MultilineTableCellRenderer());
        centerPanel.add(new JScrollPane(receiptsTable), BorderLayout.CENTER);

        statusLabel = new JLabel(" ");
        statusLabel.setHorizontalAlignment(SwingConstants.LEFT);
        centerPanel.add(statusLabel, BorderLayout.SOUTH);

        memberCombo.addActionListener(event -> {
            if (!updatingFilters) loadReceipts();
        });
        monthCombo.addActionListener(event -> {
            if (!updatingFilters) loadReceipts();
        });
        courseCombo.addActionListener(event -> {
            if (!updatingFilters) loadReceipts();
        });
        statusCombo.addActionListener(event -> {
            if (!updatingFilters) loadReceipts();
        });

        return centerPanel;
    }

    @Override
    public void onShow(Employee employee) {
        try {
            loadFilterOptions();
            loadReceipts();
        } catch (RuntimeException exception) {
            statusLabel.setText("No se han podido cargar los recibos.");
        }
    }

    private void loadFilterOptions() {
        Integer selectedMemberId = getSelectedMemberId();
        YearMonth selectedMonth = getSelectedMonth();
        Integer selectedCourseId = getSelectedCourseId();
        ReceiptStatus selectedStatus = getSelectedStatus();

        updatingFilters = true;
        try {
            memberCombo.removeAllItems();
            monthCombo.removeAllItems();
            courseCombo.removeAllItems();
            statusCombo.removeAllItems();

            memberCombo.addItem(new MemberOption(null, "Todos"));
            for (MemberOption member : service.findAllMembers()) {
                memberCombo.addItem(member);
            }

            monthCombo.addItem(new MonthOption(null, "Todos"));
            for (YearMonth month : service.findReceiptMonths()) {
                monthCombo.addItem(new MonthOption(month, month.format(MONTH_FORMATTER)));
            }

            courseCombo.addItem(new CourseOption(null, "Todos"));
            for (CourseOption course : service.findAllCourses()) {
                courseCombo.addItem(course);
            }

            statusCombo.addItem(new StatusOption(null, "Todos"));
            for (ReceiptStatus status : ReceiptStatus.values()) {
                statusCombo.addItem(new StatusOption(status, statusDisplayName(status)));
            }

            memberCombo.setSelectedItem(findMemberOption(selectedMemberId));
            monthCombo.setSelectedItem(findMonthOption(selectedMonth));
            courseCombo.setSelectedItem(findCourseOption(selectedCourseId));
            statusCombo.setSelectedItem(findStatusOption(selectedStatus));
        } finally {
            updatingFilters = false;
        }
    }

    private void loadReceipts() {
        if (updatingFilters) {
            return;
        }

        try {
            List<ReceiptView> receipts = service.findReceipts(
                    getSelectedMemberId(),
                    getSelectedMonth(),
                    getSelectedCourseId(),
                    getSelectedStatus());

            tableModel.setRows(receipts);
            statusLabel.setText(receipts.isEmpty()
                    ? "No hay recibos con los filtros seleccionados."
                    : "Recibos encontrados: " + receipts.size());
        } catch (RuntimeException exception) {
            tableModel.setRows(List.of());
            statusLabel.setText("No se han podido cargar los recibos.");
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

    private ReceiptStatus getSelectedStatus() {
        StatusOption option = (StatusOption) statusCombo.getSelectedItem();
        return option == null ? null : option.status();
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

    private StatusOption findStatusOption(ReceiptStatus status) {
        for (int i = 0; i < statusCombo.getItemCount(); i++) {
            StatusOption option = statusCombo.getItemAt(i);
            if (option.status() == status) {
                return option;
            }
        }
        return statusCombo.getItemAt(0);
    }

    private static String statusDisplayName(ReceiptStatus status) {
        return switch (status) {
            case ISSUED -> "Emitido";
            case ACCEPTED -> "Aceptado";
            case RETURNED -> "Devuelto";
            case RECLAMADO -> "Reclamado";
        };
    }

    private record MonthOption(YearMonth value, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private record StatusOption(ReceiptStatus status, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private static final class ReceiptsTableModel extends AbstractTableModel {

        private static final String[] COLUMNS = {
                "Nº recibo", "Socio", "Concepto", "Fecha de emisión",
                "Fecha de valor", "Importe", "Tipo", "Nº reclamación", "Estado"
        };

        private List<ReceiptView> rows = new ArrayList<>();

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
            ReceiptView receipt = rows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> String.valueOf(receipt.id());
                case 1 -> receipt.memberName();
                case 2 -> receipt.concept();
                case 3 -> receipt.emissionDate().format(DATE_FORMATTER);
                case 4 -> receipt.valueDate().format(DATE_FORMATTER);
                case 5 -> CURRENCY_FORMAT.format(receipt.amount());
                case 6 -> receipt.isIncorriente() ? "Reemisión" : "Normal";
                case 7 -> String.valueOf(receipt.claimCount());
                case 8 -> statusDisplayName(receipt.status());
                default -> "";
            };
        }

        private void setRows(List<ReceiptView> newRows) {
            this.rows = new ArrayList<>(newRows);
            fireTableDataChanged();
        }
    }
}
