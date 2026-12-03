package ips.clubmanagement.ui.auditor.incident;

import ips.clubmanagement.model.entity.incident.Incident;
import ips.clubmanagement.model.entity.incident.IncidentType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class IncidentListPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Consumer<Incident> onSelectionCallback;
    private final IncidentTableModel tableModel;
    private final JTable incidentTable;

    private JComboBox<TypeFilterOption> typeFilterCombo;
    private JComboBox<SortCriterion> sortCriterionCombo;
    private JToggleButton sortDirectionButton;

    private List<IncidentRow> allRows = new ArrayList<>();
    private List<IncidentRow> visibleRows = new ArrayList<>();

    public IncidentListPanel(Consumer<Incident> onSelectionCallback) {
        this.onSelectionCallback = onSelectionCallback;
        this.tableModel = new IncidentTableModel();
        this.incidentTable = new JTable(tableModel);

        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 5));

        add(createControlBar(), BorderLayout.NORTH);
        add(createTableScrollPane(), BorderLayout.CENTER);
    }

    private JPanel createControlBar() {
        JPanel controlPanel = new JPanel(new GridLayout(2, 1, 0, 6));

        // Row 1: Filter by IncidentType
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        filterRow.add(new JLabel("Tipo:"));
        typeFilterCombo = new JComboBox<>();
        typeFilterCombo.addItem(new TypeFilterOption(null, "Todos los tipos"));
        for (IncidentType type : IncidentType.values()) {
            typeFilterCombo.addItem(new TypeFilterOption(type, type.toString()));
        }
        typeFilterCombo.addActionListener(e -> applyFiltersAndSort());
        filterRow.add(typeFilterCombo);

        // Row 2: Sort by Date or Author (Asc / Desc)
        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        sortRow.add(new JLabel("Ordenar por:"));
        sortCriterionCombo = new JComboBox<>(SortCriterion.values());
        sortCriterionCombo.addActionListener(e -> applyFiltersAndSort());
        sortRow.add(sortCriterionCombo);

        sortDirectionButton = new JToggleButton("Descendente ↓", true);
        sortDirectionButton.addActionListener(e -> {
            boolean isDesc = sortDirectionButton.isSelected();
            sortDirectionButton.setText(isDesc ? "Descendente ↓" : "Ascendente ↑");
            applyFiltersAndSort();
        });
        sortRow.add(sortDirectionButton);

        controlPanel.add(filterRow);
        controlPanel.add(sortRow);
        return controlPanel;
    }

    private JScrollPane createTableScrollPane() {
        incidentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        incidentTable.setRowHeight(28);
        incidentTable.getTableHeader().setReorderingAllowed(false);

        incidentTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int selectedRow = incidentTable.getSelectedRow();
                if (selectedRow >= 0 && selectedRow < visibleRows.size()) {
                    onSelectionCallback.accept(visibleRows.get(selectedRow).incident());
                } else {
                    onSelectionCallback.accept(null);
                }
            }
        });

        return new JScrollPane(incidentTable);
    }

    public void setIncidents(List<Incident> incidents) {
        this.allRows = incidents.stream()
                .map(IncidentRow::fromIncident)
                .collect(Collectors.toList());
        applyFiltersAndSort();
    }

    private void applyFiltersAndSort() {
        TypeFilterOption selectedType = (TypeFilterOption) typeFilterCombo.getSelectedItem();
        SortCriterion criterion = (SortCriterion) sortCriterionCombo.getSelectedItem();
        boolean descending = sortDirectionButton.isSelected();

        Comparator<IncidentRow> comparator = (criterion == SortCriterion.AUTHOR)
                ? Comparator.comparing(IncidentRow::authorLabel, String.CASE_INSENSITIVE_ORDER)
                : Comparator.comparing(row -> row.incident().createdAt());

        if (descending) {
            comparator = comparator.reversed();
        }

        this.visibleRows = allRows.stream()
                .filter(row -> selectedType == null || selectedType.type() == null
                        || row.incident().type() == selectedType.type())
                .sorted(comparator)
                .collect(Collectors.toList());

        incidentTable.clearSelection();
        tableModel.fireTableDataChanged();
        onSelectionCallback.accept(null);
    }

    // --- Helper types ---

    private record TypeFilterOption(IncidentType type, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private enum SortCriterion {
        DATE("Fecha de creación"),
        AUTHOR("Autor");

        private final String label;

        SortCriterion(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record IncidentRow(Incident incident, String authorLabel) {
        static IncidentRow fromIncident(Incident incident) {
            String author = resolveInitialAuthor(incident);
            return new IncidentRow(incident, author);
        }

        private static String resolveInitialAuthor(Incident incident) {
            return incident.changes().stream()
                    .min(Comparator.comparing(Incident.Change::changedAt))
                    .map(c -> {
                        var authId = c.authorId();
                        return authId == -1 ? "Sistema" :
                        "Empleado #" + c.authorId();
                    })
                    .orElseGet(() -> incident.comments().stream()
                            .min(Comparator.comparing(Incident.Comment::commentedAt))
                            .map(c -> c.employeeId() != null ? "Empleado #" + c.employeeId() : "Anónimo")
                            .orElse("Sistema"));
        }
    }

    private class IncidentTableModel extends AbstractTableModel {
        private final String[] columns = {"Fecha creación", "Tipo", "Autor"};

        @Override
        public int getRowCount() {
            return visibleRows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            IncidentRow row = visibleRows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> row.incident().createdAt().format(DATE_FORMATTER);
                case 1 -> row.incident().type();
                case 2 -> row.authorLabel();
                default -> "";
            };
        }
    }
}