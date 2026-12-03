package ips.clubmanagement.ui.auditor.memberdata;

import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;
import ips.clubmanagement.model.entity.member.auditing.DataRequestStatus;
import ips.clubmanagement.model.entity.member.auditing.DataRequestType;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;

public class DataRequestListPanel extends JPanel {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Consumer<BaseDataRequest> onSelectionCallback;
    private final RequestTableModel tableModel = new RequestTableModel();
    private final JTable requestTable = new JTable(tableModel);
    private JComboBox<TypeFilter> typeFilter;
    private JComboBox<StatusFilter> statusFilter;
    private JComboBox<SortCriterion> sortCriterion;
    private JToggleButton directionButton;
    private List<BaseDataRequest> allRequests = List.of();
    private List<BaseDataRequest> visibleRequests = List.of();

    public DataRequestListPanel(Consumer<BaseDataRequest> onSelectionCallback) {
        this.onSelectionCallback = onSelectionCallback;
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 5));
        add(createControlBar(), BorderLayout.NORTH);
        add(createTable(), BorderLayout.CENTER);
    }

    public void setRequests(List<BaseDataRequest> requests) {
        allRequests = requests == null ? List.of() : List.copyOf(requests);
        applyFiltersAndSort();
    }

    private JPanel createControlBar() {
        JPanel controls = new JPanel(new GridLayout(3, 1, 0, 6));

        JPanel typeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        typeRow.add(new JLabel("Tipo:"));
        typeFilter = new JComboBox<>(TypeFilter.values());
        typeFilter.addActionListener(event -> applyFiltersAndSort());
        typeRow.add(typeFilter);

        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        statusRow.add(new JLabel("Estado:"));
        statusFilter = new JComboBox<>(StatusFilter.values());
        statusFilter.addActionListener(event -> applyFiltersAndSort());
        statusRow.add(statusFilter);

        JPanel sortRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        sortRow.add(new JLabel("Ordenar por:"));
        sortCriterion = new JComboBox<>(SortCriterion.values());
        sortCriterion.addActionListener(event -> applyFiltersAndSort());
        sortRow.add(sortCriterion);
        directionButton = new JToggleButton("Descendente ↓", true);
        directionButton.addActionListener(event -> {
            directionButton.setText(directionButton.isSelected() ? "Descendente ↓" : "Ascendente ↑");
            applyFiltersAndSort();
        });
        sortRow.add(directionButton);

        controls.add(typeRow);
        controls.add(statusRow);
        controls.add(sortRow);
        return controls;
    }

    private JScrollPane createTable() {
        requestTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        requestTable.setRowHeight(28);
        requestTable.getTableHeader().setReorderingAllowed(false);
        requestTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                int selected = requestTable.getSelectedRow();
                onSelectionCallback.accept(selected >= 0 && selected < visibleRequests.size()
                        ? visibleRequests.get(selected) : null);
            }
        });
        return new JScrollPane(requestTable);
    }

    private void applyFiltersAndSort() {
        if (typeFilter == null) return;
        TypeFilter selectedType = (TypeFilter) typeFilter.getSelectedItem();
        StatusFilter selectedStatus = (StatusFilter) statusFilter.getSelectedItem();
        SortCriterion criterion = (SortCriterion) sortCriterion.getSelectedItem();
        Comparator<BaseDataRequest> comparator = criterion == SortCriterion.REVIEWED
                ? Comparator.comparing(request -> request.reviewedAt(), Comparator.nullsLast(Comparator.naturalOrder()))
                : Comparator.comparing(BaseDataRequest::requestedAt);
        if (directionButton.isSelected()) comparator = comparator.reversed();

        visibleRequests = allRequests.stream()
                .filter(request -> selectedType == null || selectedType.type == null
                        || request.type() == selectedType.type)
                .filter(request -> selectedStatus == null || selectedStatus.status == null
                        || request.status() == selectedStatus.status)
                .sorted(comparator)
                .collect(Collectors.toCollection(ArrayList::new));
        requestTable.clearSelection();
        tableModel.fireTableDataChanged();
        onSelectionCallback.accept(null);
    }

    private enum TypeFilter {
        ALL(null, "Todas"), RECTIFICATION(DataRequestType.RECTIFICATION, "Rectificación"),
        DELETION(DataRequestType.DELETION, "Eliminación");
        private final DataRequestType type;
        private final String label;
        TypeFilter(DataRequestType type, String label) { this.type = type; this.label = label; }
        @Override public String toString() { return label; }
    }

    private enum StatusFilter {
        ALL(null, "Todos"), PENDING(DataRequestStatus.PENDING, "Pendiente"),
        ACCEPTED(DataRequestStatus.ACCEPTED, "Aceptada"), REJECTED(DataRequestStatus.REJECTED, "Rechazada");
        private final DataRequestStatus status;
        private final String label;
        StatusFilter(DataRequestStatus status, String label) { this.status = status; this.label = label; }
        @Override public String toString() { return label; }
    }

    private enum SortCriterion {
        REQUESTED("Fecha de solicitud"), REVIEWED("Fecha de resolución");
        private final String label;
        SortCriterion(String label) { this.label = label; }
        @Override public String toString() { return label; }
    }

    private class RequestTableModel extends AbstractTableModel {
        private final String[] columns = {"Solicitud", "Socio", "Tipo", "Fecha", "Estado"};

        @Override public int getRowCount() { return visibleRequests.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int column) { return columns[column]; }

        @Override
        public Object getValueAt(int row, int column) {
            BaseDataRequest request = visibleRequests.get(row);
            return switch (column) {
                case 0 -> request.requestId();
                case 1 -> "Socio #" + request.memberId();
                case 2 -> request.type() == DataRequestType.RECTIFICATION ? "Rectificación" : "Eliminación";
                case 3 -> request.requestedAt().format(FORMATTER);
                case 4 -> switch (request.status()) {
                    case PENDING -> "Pendiente";
                    case ACCEPTED -> "Aceptada";
                    case REJECTED -> "Rechazada";
                };
                default -> "";
            };
        }
    }
}
