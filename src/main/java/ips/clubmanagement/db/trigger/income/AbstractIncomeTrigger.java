package ips.clubmanagement.db.trigger.income;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ScalarHandler;
import org.h2.api.Trigger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Base para los triggers de H2 que generan ingresos previstos (FORESEEN_INCOME)
 * e ingresos ganados (MADE_INCOME).
 *
 * IMPORTANTE: la Connection que recibe fire() es la de la transaccion que dispara el trigger.
 * No hay que pedir conexiones al pool (Hikari), ni cerrarla, ni hacer commit/rollback sobre ella.
 */
public abstract class AbstractIncomeTrigger implements Trigger {

    protected static final String STATUS_ACCEPTED = "ACCEPTED";

    // FORESEEN_INCOME(id, type, entity_id, amount, created_at)
    private static final String SQL_FIND_FORESEEN =
            "SELECT id FROM foreseen_income WHERE type = ? AND entity_id = ?";
    private static final String SQL_INSERT_FORESEEN =
            "INSERT INTO foreseen_income (type, entity_id, amount) VALUES (?, ?, ?)";

    // MADE_INCOME(id, foreseen_income_id, description, made_income, made_at)
    // Requiere que id sea AUTO_INCREMENT en reset.sql
    private static final String SQL_INSERT_MADE =
            "INSERT INTO made_income (foreseen_income_id, description, made_income) VALUES (?, ?, ?)";

    // nombre de columna (mayusculas) -> posicion en el Object[] que entrega H2
    private final Map<String, Integer> columns = new HashMap<>();
    private final QueryRunner runner = new QueryRunner();

    @Override
    public void init(Connection conn, String schemaName, String triggerName,
                     String tableName, boolean before, int type) throws SQLException {
        String sql = "SELECT COLUMN_NAME, ORDINAL_POSITION FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schemaName);
            ps.setString(2, tableName);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    columns.put(rs.getString(1).toUpperCase(Locale.ROOT), rs.getInt(2) - 1);
                }
            }
        }
    }

    /** Valor de una columna dentro de la fila que entrega H2 */
    protected Object get(Object[] row, String column) {
        Integer idx = columns.get(column.toUpperCase(Locale.ROOT));
        if (idx == null) {
            throw new IllegalStateException("Columna no encontrada en la tabla del trigger: " + column);
        }
        return row[idx];
    }

    protected boolean isAccepted(Object status) {
        return status != null && STATUS_ACCEPTED.equals(status.toString());
    }

    /** Devuelve el id del ingreso previsto, creandolo si todavia no existe (idempotente). */
    protected Object ensureForeseenIncome(Connection conn, String incomeType,
                                          Object entityId, Object amount) throws SQLException {
        Object id = runner.query(conn, SQL_FIND_FORESEEN, new ScalarHandler<Object>(), incomeType, entityId);
        if (id == null) {
            runner.update(conn, SQL_INSERT_FORESEEN, incomeType, entityId, amount);
            id = runner.query(conn, SQL_FIND_FORESEEN, new ScalarHandler<Object>(), incomeType, entityId);
        }
        return id;
    }

    protected void registerMadeIncome(Connection conn, Object foreseenIncomeId,
                                      Object amount, String description) throws SQLException {
        runner.update(conn, SQL_INSERT_MADE, foreseenIncomeId, description, amount);
    }

    @Override
    public void close() {
        // nada que liberar
    }

    @Override
    public void remove() {
        // nada que liberar
    }
}