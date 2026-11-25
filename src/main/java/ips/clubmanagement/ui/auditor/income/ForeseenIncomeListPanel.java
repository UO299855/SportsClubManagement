package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.entity.income.IncomeType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class ForeseenIncomeListPanel extends JPanel {
    private static final String DESCENDING_TEXT = "Descendente ↓";
    private static final String ASCENDING_TEXT = "Ascendente ↑";

    private final Consumer<ForeseenIncome> onSelectionCallback;
    private final ForeseenIncomeTableModel tableModel;
    private final JTable incomeTable;

    private JComboBox<IncomeTypeFilterOption> typeFilterCombo;
    private JComboBox<IncomeSortCriterion> sortCriterionCombo;
    private JToggleButton sortDirectionButton;

    private List<IncomeAuditRow> allRows = new ArrayList<>();

    public ForeseenIncomeListPanel(Consumer<ForeseenIncome> onSelectionCallback) {
        this.onSelectionCallback = onSelectionCallback;
        this.tableModel = new ForeseenIncomeTableModel();
        this.incomeTable = new JTable(tableModel);

        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 5));

        add(createControlBar(), BorderLayout.NORTH);
        add(createTableScrollPane(), BorderLayout.CENTER);
    }

    public void setIncomes(List<ForeseenIncome> incomes) {
        this.allRows = incomes.stream()
                .map(IncomeAuditRow::from)
                .collect(Collectors.toList());
        applyFiltersAndSort();
    }

    // --- UI construction ---

    private JPanel createControlBar() {
        JPanel controlPanel = new JPanel(new GridLayout(2, 1, 0, 6));
        controlPanel.add(createFilterRow());
        controlPanel.add(createSortRow());
        return controlPanel;
    }

    private JPanel createFilterRow() {
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filterRow.add(new JLabel("Tipo:"));

        typeFilterCombo = new JComboBox<>();
        typeFilterCombo.addItem(IncomeTypeFilterOption.all());
        for (IncomeType type : IncomeType.values()) {
            typeFilterCombo.addItem(IncomeTypeFilterOption.of(type));
        }
        typeFilterCombo.addActionListener(e -> applyFiltersAndSort());
        filterRow.add(typeFilterCombo);
        return filterRow;
    }

    private JPanel createSortRow() {
        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        sortRow.add(new JLabel("Ordenar por:"));

        sortCriterionCombo = new JComboBox<>(IncomeSortCriterion.values());
        sortCriterionCombo.addActionListener(e -> applyFiltersAndSort());
        sortRow.add(sortCriterionCombo);

        sortDirectionButton = new JToggleButton(DESCENDING_TEXT, true);
        sortDirectionButton.addActionListener(e -> {
            sortDirectionButton.setText(sortDirectionButton.isSelected() ? DESCENDING_TEXT : ASCENDING_TEXT);
            applyFiltersAndSort();
        });
        sortRow.add(sortDirectionButton);
        return sortRow;
    }

    private JScrollPane createTableScrollPane() {
        incomeTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        incomeTable.setRowHeight(28);
        incomeTable.getTableHeader().setReorderingAllowed(false);
        alignAmountColumnsToRight();

        incomeTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                notifySelection();
            }
        });

        return new JScrollPane(incomeTable);
    }

    private void alignAmountColumnsToRight() {
        DefaultTableCellRenderer rightRenderer = new DefaultTableCellRenderer();
        rightRenderer.setHorizontalAlignment(SwingConstants.RIGHT);
        incomeTable.getColumnModel().getColumn(ForeseenIncomeTableModel.COLUMN_FORESEEN).setCellRenderer(rightRenderer);
        incomeTable.getColumnModel().getColumn(ForeseenIncomeTableModel.COLUMN_COLLECTED).setCellRenderer(rightRenderer);
        incomeTable.getColumnModel().getColumn(ForeseenIncomeTableModel.COLUMN_PENDING).setCellRenderer(rightRenderer);
    }

    // --- Behaviour ---

    private void notifySelection() {
        ForeseenIncome selected = tableModel.findRowAt(incomeTable.getSelectedRow())
                .map(IncomeAuditRow::income)
                .orElse(null);
        onSelectionCallback.accept(selected);
    }

    private void applyFiltersAndSort() {
        IncomeTypeFilterOption selectedType = (IncomeTypeFilterOption) typeFilterCombo.getSelectedItem();
        IncomeSortCriterion criterion = (IncomeSortCriterion) sortCriterionCombo.getSelectedItem();
        boolean descending = sortDirectionButton.isSelected();

        List<IncomeAuditRow> visibleRows = allRows.stream()
                .filter(row -> selectedType == null || selectedType.matches(row))
                .sorted(criterion.comparator(descending))
                .collect(Collectors.toList());

        incomeTable.clearSelection();
        tableModel.setRows(visibleRows);
        onSelectionCallback.accept(null);
    }
}