package ips.clubmanagement.db.trigger.income;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * AFTER INSERT ON voucher_purchase
 * Si origin = 'PURCHASE', la compra del bono es ingreso previsto y ganado a la vez.
 */
public class VoucherPurchaseTrigger extends AbstractIncomeTrigger {

    private static final String INCOME_TYPE = "VOUCHER_PURCHASE";

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (newRow == null) {
            return;
        }
        Object origin = get(newRow, "origin");
        if (origin == null || !"PURCHASE".equals(origin.toString())) {
            return;
        }

        Object id = get(newRow, "id");
        Object totalPaid = get(newRow, "total_paid");

        Object foreseenId = ensureForeseenIncome(conn, INCOME_TYPE, id, totalPaid);
        registerMadeIncome(conn, foreseenId, totalPaid, "Compra de bonos");
    }
}