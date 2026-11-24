package ips.clubmanagement.ui.auditor.facilities;

import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Voucher;
import ips.clubmanagement.model.entity.VoucherPurchase;
import ips.clubmanagement.model.entity.VoucherType;
import ips.clubmanagement.model.entity.VoucherUse;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class VoucherUseAuditPanel extends JPanel {
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String ALL_TYPES_OPTION = "Todos los tipos de bono";

    private final VoucherUseTableModel tableModel;
    private final JTable table;

    private JComboBox<String> voucherTypeFilterCombo;
    private JComboBox<SortField> sortFieldCombo;
    private JToggleButton sortDirectionButton;

    private List<VoucherUseRow> allRows = new ArrayList<>();
    private List<VoucherUseRow> visibleRows = new ArrayList<>();
    private boolean updatingFilterItems = false;

    public VoucherUseAuditPanel() {
        this.tableModel = new VoucherUseTableModel();
        this.table = new JTable(tableModel);

        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        add(createControlBar(), BorderLayout.NORTH);
        add(createTableScrollPane(), BorderLayout.CENTER);
    }

    private JPanel createControlBar() {
        JPanel controlBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));

        controlBar.add(new JLabel("Tipo de bono:"));
        voucherTypeFilterCombo = new JComboBox<>();
        voucherTypeFilterCombo.addItem(ALL_TYPES_OPTION);
        voucherTypeFilterCombo.addActionListener(e -> {
            if (!updatingFilterItems) {
                applyFiltersAndSort();
            }
        });
        controlBar.add(voucherTypeFilterCombo);

        controlBar.add(Box.createHorizontalStrut(12));

        controlBar.add(new JLabel("Ordenar por:"));
        sortFieldCombo = new JComboBox<>(SortField.values());
        sortFieldCombo.setSelectedItem(SortField.USED_AT);
        sortFieldCombo.addActionListener(e -> applyFiltersAndSort());
        controlBar.add(sortFieldCombo);

        sortDirectionButton = new JToggleButton("Descendente ↓", true);
        sortDirectionButton.addActionListener(e -> {
            boolean isDesc = sortDirectionButton.isSelected();
            sortDirectionButton.setText(isDesc ? "Descendente ↓" : "Ascendente ↑");
            applyFiltersAndSort();
        });
        controlBar.add(sortDirectionButton);

        return controlBar;
    }

    private JScrollPane createTableScrollPane() {
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(28);
        table.getTableHeader().setReorderingAllowed(false);
        return new JScrollPane(table);
    }

    public void setVoucherUses(List<VoucherUse> voucherUses) {
        this.allRows = (voucherUses == null ? List.<VoucherUse>of() : voucherUses).stream()
                .map(VoucherUseRow::fromEntity)
                .collect(Collectors.toList());

        refreshTypeFilterOptions();
        applyFiltersAndSort();
    }

    private void refreshTypeFilterOptions() {
        updatingFilterItems = true;
        try {
            Object previousSelection = voucherTypeFilterCombo.getSelectedItem();
            voucherTypeFilterCombo.removeAllItems();
            voucherTypeFilterCombo.addItem(ALL_TYPES_OPTION);

            Set<String> distinctTypes = allRows.stream()
                    .map(VoucherUseRow::voucherTypeName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toCollection(TreeSet::new));

            for (String typeName : distinctTypes) {
                voucherTypeFilterCombo.addItem(typeName);
            }

            if (previousSelection != null && distinctTypes.contains(previousSelection.toString())) {
                voucherTypeFilterCombo.setSelectedItem(previousSelection);
            } else {
                voucherTypeFilterCombo.setSelectedItem(ALL_TYPES_OPTION);
            }
        } finally {
            updatingFilterItems = false;
        }
    }

    private void applyFiltersAndSort() {
        String selectedType = (String) voucherTypeFilterCombo.getSelectedItem();
        SortField sortField = (SortField) sortFieldCombo.getSelectedItem();
        boolean descending = sortDirectionButton.isSelected();

        Comparator<VoucherUseRow> comparator = buildComparator(sortField);
        if (descending) {
            comparator = comparator.reversed();
        }

        this.visibleRows = allRows.stream()
                .filter(row -> selectedType == null
                        || ALL_TYPES_OPTION.equals(selectedType)
                        || selectedType.equals(row.voucherTypeName()))
                .sorted(comparator)
                .collect(Collectors.toList());

        tableModel.fireTableDataChanged();
    }

    private Comparator<VoucherUseRow> buildComparator(SortField field) {
        if (field == null) {
            return Comparator.comparing(VoucherUseRow::usedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        }
        return switch (field) {
            case USE_ID -> Comparator.comparing(VoucherUseRow::useId, Comparator.nullsLast(Comparator.naturalOrder()));
            case VOUCHER_TYPE -> Comparator.comparing(VoucherUseRow::voucherTypeName, String.CASE_INSENSITIVE_ORDER);
            case USED_AT -> Comparator.comparing(VoucherUseRow::usedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case FACILITY_TYPE -> Comparator.comparing(VoucherUseRow::facilityTypeLabel, String.CASE_INSENSITIVE_ORDER);
            case FACILITY_NAME -> Comparator.comparing(VoucherUseRow::facilityName, String.CASE_INSENSITIVE_ORDER);
            case PURCHASED_AT -> Comparator.comparing(VoucherUseRow::purchasedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            case MEMBER_ID -> Comparator.comparing(VoucherUseRow::memberId, Comparator.nullsLast(Comparator.naturalOrder()));
        };
    }

    private enum SortField {
        USE_ID("ID de uso"),
        VOUCHER_TYPE("Tipo de bono"),
        USED_AT("Fecha de uso"),
        FACILITY_TYPE("Tipo de instalación"),
        FACILITY_NAME("Instalación"),
        PURCHASED_AT("Fecha de compra"),
        MEMBER_ID("ID de miembro");

        private final String label;

        SortField(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private record VoucherUseRow(
            Integer useId,
            String voucherTypeName,
            LocalDateTime usedAt,
            String facilityTypeLabel,
            String facilityName,
            LocalDateTime purchasedAt,
            Integer memberId
    ) {
        static VoucherUseRow fromEntity(VoucherUse use) {
            Voucher voucher = use.getVoucher();
            VoucherType voucherType = (voucher != null) ? voucher.getVoucherType() : null;
            VoucherPurchase purchase = (voucher != null) ? voucher.getPurchase() : null;
            Member member = (purchase != null) ? purchase.getMember() : null;
            Facility facility = use.getFacility();

            String vTypeName = (voucherType != null && voucherType.getName() != null)
                    ? voucherType.getName()
                    : "Sin tipo";

            FacilityType fType = (facility != null && facility.getType() != null)
                    ? facility.getType()
                    : (voucherType != null ? voucherType.getFacilityType() : null);
            String fTypeLabel = (fType != null) ? fType.toString() : "—";

            String fName = (facility != null && facility.getName() != null)
                    ? facility.getName()
                    : "—";

            LocalDateTime boughtAt = (purchase != null) ? purchase.getPurchasedAt() : null;
            Integer buyerId = (member != null) ? member.getId() : null;

            return new VoucherUseRow(
                    use.getId(),
                    vTypeName,
                    use.getUsedAt(),
                    fTypeLabel,
                    fName,
                    boughtAt,
                    buyerId
            );
        }
    }

    private class VoucherUseTableModel extends AbstractTableModel {
        private final String[] columns = {
                "ID Uso",
                "Tipo de bono",
                "Fecha de uso",
                "Tipo de instalación",
                "Instalación",
                "Fecha de compra",
                "ID Miembro"
        };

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
            VoucherUseRow row = visibleRows.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> row.useId() != null ? row.useId() : "—";
                case 1 -> row.voucherTypeName();
                case 2 -> row.usedAt() != null ? row.usedAt().format(DATE_FORMATTER) : "—";
                case 3 -> row.facilityTypeLabel();
                case 4 -> row.facilityName();
                case 5 -> row.purchasedAt() != null ? row.purchasedAt().format(DATE_FORMATTER) : "—";
                case 6 -> row.memberId() != null ? "#" + row.memberId() : "—";
                default -> "";
            };
        }
    }
}