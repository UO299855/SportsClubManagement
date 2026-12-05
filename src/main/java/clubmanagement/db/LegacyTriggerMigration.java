package clubmanagement.db;

import clubmanagement.db.trigger.income.FacilityRentalIncomeTrigger;
import clubmanagement.db.trigger.income.FacilityRentalRefundTrigger;
import clubmanagement.db.trigger.income.ReceiptTrigger;
import clubmanagement.db.trigger.income.VoucherPurchaseTrigger;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

final class LegacyTriggerMigration {

    private record Definition(String name, String events, String table, Class<?> implementation) { }

    private static final List<Definition> DEFINITIONS = List.of(
            new Definition("TRG_RECEIPT", "INSERT, UPDATE", "receipt", ReceiptTrigger.class),
            new Definition("TRG_VOUCHER_PURCHASE", "INSERT", "voucher_purchase", VoucherPurchaseTrigger.class),
            new Definition("TRG_FACILITY_RENTAL_INCOME", "INSERT, UPDATE", "facility_rental", FacilityRentalIncomeTrigger.class),
            new Definition("TRG_FACILITY_RENTAL_REFUND_INCOME", "UPDATE", "facility_rental_refund", FacilityRentalRefundTrigger.class)
    );

    private LegacyTriggerMigration() { }

    static void migrate(Connection conn) throws SQLException {
        if (!"H2".equalsIgnoreCase(conn.getMetaData().getDatabaseProductName())) {
            return;
        }

        List<Definition> legacy = new ArrayList<>();
        try (var query = conn.prepareStatement(
                "SELECT DISTINCT TRIGGER_NAME, JAVA_CLASS FROM INFORMATION_SCHEMA.TRIGGERS "
                        + "WHERE TRIGGER_SCHEMA = CURRENT_SCHEMA()");
             var rows = query.executeQuery()) {
            while (rows.next()) {
                String name = rows.getString("TRIGGER_NAME");
                String javaClass = rows.getString("JAVA_CLASS");
                for (Definition definition : DEFINITIONS) {
                    if (definition.name().equals(name)
                            && ("ips." + definition.implementation().getName()).equals(javaClass)) {
                        legacy.add(definition);
                    }
                }
            }
        }

        try (var statement = conn.createStatement()) {
            for (Definition definition : legacy) {
                statement.execute("DROP TRIGGER " + definition.name());
                try {
                    statement.execute(createTrigger(definition, definition.implementation().getName(), false));
                } catch (SQLException failure) {
                    try {
                        statement.execute(createTrigger(definition, "ips." + definition.implementation().getName(), true));
                    } catch (SQLException restoreFailure) {
                        failure.addSuppressed(restoreFailure);
                    }
                    throw failure;
                }
            }
        }
    }

    private static String createTrigger(Definition definition, String implementation, boolean force) {
        return "CREATE " + (force ? "FORCE " : "") + "TRIGGER " + definition.name() + " AFTER "
                + definition.events() + " ON " + definition.table() + " FOR EACH ROW CALL \""
                + implementation + "\"";
    }
}
