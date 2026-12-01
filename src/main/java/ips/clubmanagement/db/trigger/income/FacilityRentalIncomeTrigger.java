package ips.clubmanagement.db.trigger.income;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Registra la contabilidad del alquiler a terceros.
 * El ingreso previsto se crea al insertar el alquiler y no se modifica nunca.
 */
public class FacilityRentalIncomeTrigger extends AbstractIncomeTrigger {

    private static final String INCOME_TYPE = "THIRD_PARTY_RENTAL";

    @Override
    public void fire(Connection conn, Object[] oldRow, Object[] newRow) throws SQLException {
        if (newRow == null) {
            return;
        }

        Object rentalId = get(newRow, "id");
        BigDecimal usagePrice = (BigDecimal) get(newRow, "usage_price");
        BigDecimal compensation = (BigDecimal) get(newRow, "compensation_amount");
        BigDecimal rentalIncome = usagePrice.subtract(compensation);
        Object foreseenId = ensureForeseenIncome(conn, INCOME_TYPE, rentalId, rentalIncome);

        if (oldRow == null) {
            return;
        }

        String oldStatus = String.valueOf(get(oldRow, "status"));
        String newStatus = String.valueOf(get(newRow, "status"));
        if ("CANCELLED".equals(newStatus) && !"CANCELLED".equals(oldStatus)) {
            registerMadeIncome(conn, foreseenId, BigDecimal.ZERO,
                    "Alquiler cancelado: " + get(newRow, "cancellation_reason"));
        } else if ("COMPLETED".equals(newStatus) && !"COMPLETED".equals(oldStatus)) {
            registerMadeIncome(conn, foreseenId, rentalIncome,
                    "Ingreso por alquiler de instalación");
            if ("BAD".equals(String.valueOf(get(newRow, "inspection_result")))) {
                BigDecimal deposit = (BigDecimal) get(newRow, "deposit_amount");
                registerMadeIncome(conn, foreseenId, deposit,
                        "Fianza retenida por el estado de la instalación");
            }
        }
    }
}
