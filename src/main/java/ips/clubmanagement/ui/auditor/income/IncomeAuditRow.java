package ips.clubmanagement.ui.auditor.income;

import ips.clubmanagement.model.entity.income.ForeseenIncome;
import ips.clubmanagement.model.entity.income.MadeIncome;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Presentation model: a foreseen income together with the amounts derived from its made incomes.
 */
record IncomeAuditRow(ForeseenIncome income, BigDecimal collected) {

    static IncomeAuditRow from(ForeseenIncome income) {
        BigDecimal collected = income.incomeMade().stream()
                .map(MadeIncome::madeIncome)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new IncomeAuditRow(income, collected);
    }

    BigDecimal pending() {
        return income.amount().subtract(collected);
    }

    /** Collected percentage over the foreseen amount, clamped to the range [0, 100]. */
    int collectedPercentage() {
        if (income.amount().signum() == 0) {
            return 0;
        }
        int percentage = collected.multiply(BigDecimal.valueOf(100))
                .divide(income.amount(), 0, RoundingMode.DOWN)
                .intValue();
        return Math.max(0, Math.min(percentage, 100));
    }
}