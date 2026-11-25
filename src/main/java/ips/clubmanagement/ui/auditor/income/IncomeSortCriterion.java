package ips.clubmanagement.ui.auditor.income;

import java.util.Comparator;

enum IncomeSortCriterion {
    DATE("Fecha de creación",
            Comparator.comparing(row -> row.income().createdAt())),
    FORESEEN_AMOUNT("Importe previsto",
            Comparator.comparing(row -> row.income().amount())),
    COLLECTED_AMOUNT("Importe cobrado",
            Comparator.comparing(IncomeAuditRow::collected)),
    PENDING_AMOUNT("Importe pendiente",
            Comparator.comparing(IncomeAuditRow::pending)),
    TYPE("Tipo",
            Comparator.comparing(row -> row.income().type().getDisplayName(), String.CASE_INSENSITIVE_ORDER));

    private final String label;
    private final Comparator<IncomeAuditRow> comparator;

    IncomeSortCriterion(String label, Comparator<IncomeAuditRow> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    Comparator<IncomeAuditRow> comparator(boolean descending) {
        return descending ? comparator.reversed() : comparator;
    }

    @Override
    public String toString() {
        return label;
    }
}