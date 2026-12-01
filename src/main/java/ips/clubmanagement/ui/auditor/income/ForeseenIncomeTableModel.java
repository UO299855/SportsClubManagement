package ips.clubmanagement.ui.auditor.income;

import javax.swing.table.AbstractTableModel;
import java.util.List;
import java.util.Optional;

final class ForeseenIncomeTableModel extends AbstractTableModel {
    static final int COLUMN_DATE = 0;
    static final int COLUMN_TYPE = 1;
    static final int COLUMN_FORESEEN = 2;
    static final int COLUMN_COLLECTED = 3;
    static final int COLUMN_PENDING = 4;

    private static final String[] COLUMN_NAMES = {
            "Fecha creacion", "Tipo", "Importe previsto", "Realizado", "Diferencia"
    };

    private List<IncomeAuditRow> rows = List.of();

    void setRows(List<IncomeAuditRow> newRows) {
        this.rows = List.copyOf(newRows);
        fireTableDataChanged();
    }

    Optional<IncomeAuditRow> findRowAt(int rowIndex) {
        if (rowIndex < 0 || rowIndex >= rows.size()) {
            return Optional.empty();
        }
        return Optional.of(rows.get(rowIndex));
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMN_NAMES.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMN_NAMES[column];
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {
        IncomeAuditRow row = rows.get(rowIndex);
        return switch (columnIndex) {
            case COLUMN_DATE -> IncomeFormats.dateTime(row.income().createdAt());
            case COLUMN_TYPE -> row.income().type().getDisplayName();
            case COLUMN_FORESEEN -> IncomeFormats.money(row.income().amount());
            case COLUMN_COLLECTED -> IncomeFormats.money(row.collected());
            case COLUMN_PENDING -> IncomeFormats.money(row.pending());
            default -> "";
        };
    }
}
