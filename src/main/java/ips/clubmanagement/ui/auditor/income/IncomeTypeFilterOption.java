package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.model.entity.income.IncomeType;

/**
 * Combo box option. A {@code null} type means "no filtering".
 */
record IncomeTypeFilterOption(IncomeType type, String label) {

    static IncomeTypeFilterOption all() {
        return new IncomeTypeFilterOption(null, "Todos los tipos");
    }

    static IncomeTypeFilterOption of(IncomeType type) {
        return new IncomeTypeFilterOption(type, type.getDisplayName());
    }

    boolean matches(IncomeAuditRow row) {
        return type == null || row.income().type() == type;
    }

    @Override
    public String toString() {
        return label;
    }
}