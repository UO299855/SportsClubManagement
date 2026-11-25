package ips.clubmanagement.db.trigger.income;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * AFTER INSERT, UPDATE ON receipt
 * - INSERT: el recibo genera un ingreso previsto (y ganado si ya nace como ACCEPTED).
 * - UPDATE: si el recibo pasa a ACCEPTED, se registra el ingreso ganado.
 */
public class ReceiptTrigger extends AbstractIncomeTrigger {

    private static final String INCOME_TYPE = "RECEIPT";

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        boolean isInsert = (oldRow == null);

        Object id = get(newRow, "id");
        Object amount = get(newRow, "amount");
        boolean newAccepted = isAccepted(get(newRow, "status"));
        boolean wasAccepted = !isInsert && isAccepted(get(oldRow, "status"));

        if (isInsert) {
            ensureForeseenIncome(conn, INCOME_TYPE, id, amount);
        }

        if (newAccepted && !wasAccepted) {
            Object foreseenId = ensureForeseenIncome(conn, INCOME_TYPE, id, amount);
            registerMadeIncome(conn, foreseenId, amount, "Cobro de recibo");
        }
    }
}