package ips.clubmanagement.db.trigger.income;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

public class FacilityRentalRefundTrigger extends AbstractIncomeTrigger {

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (oldRow == null || newRow == null || get(oldRow, "approved_at") != null
                || get(newRow, "approved_at") == null) {
            return;
        }

        Object rentalId = get(newRow, "rental_id");
        BigDecimal rentalIncome;
        try (var sql = conn.prepareStatement(
                "SELECT usage_price - compensation_amount FROM facility_rental WHERE id = ?")) {
            sql.setObject(1, rentalId);
            try (var row = sql.executeQuery()) {
                if (!row.next()) {
                    throw new SQLException("El alquiler de la devolución no existe.");
                }
                rentalIncome = row.getBigDecimal(1);
            }
        }
        Object incomeId = ensureForeseenIncome(conn, "THIRD_PARTY_RENTAL", rentalId, rentalIncome);
        recordRefund(conn, incomeId, (BigDecimal) get(newRow, "usage_amount"),
                "Registro del cobro previo del alquiler", "Devolución del alquiler");
        recordRefund(conn, incomeId, (BigDecimal) get(newRow, "deposit_amount"),
                "Registro de la fianza cobrada previamente", "Devolución de la fianza");
    }

    private void recordRefund(Connection conn, Object incomeId, BigDecimal amount,
                              String chargeDescription, String refundDescription)
            throws SQLException {
        if (amount.signum() > 0) {
            registerMadeIncome(conn, incomeId, amount, chargeDescription);
            registerMadeIncome(conn, incomeId, amount.negate(), refundDescription);
        }
    }
}
