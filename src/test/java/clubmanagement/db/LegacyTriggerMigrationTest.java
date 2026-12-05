package clubmanagement.db;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

class LegacyTriggerMigrationTest {

    @Test
    void migratesExistingTriggersWithoutLosingDataOrDuplicatingMovements() throws Exception {
        try (Connection conn = database()) {
            try (var statement = conn.createStatement()) {
                statement.execute("INSERT INTO club_member(id, name) VALUES (1, 'Socio')");
                statement.execute("CREATE FORCE TRIGGER trg_receipt AFTER INSERT, UPDATE ON receipt "
                        + "FOR EACH ROW CALL \"ips.clubmanagement.db.trigger.income.ReceiptTrigger\"");
                statement.execute("CREATE FORCE TRIGGER trg_voucher_purchase AFTER INSERT ON voucher_purchase "
                        + "FOR EACH ROW CALL \"ips.clubmanagement.db.trigger.income.VoucherPurchaseTrigger\"");
                statement.execute("CREATE FORCE TRIGGER trg_facility_rental_income AFTER INSERT, UPDATE ON facility_rental "
                        + "FOR EACH ROW CALL \"ips.clubmanagement.db.trigger.income.FacilityRentalIncomeTrigger\"");
                statement.execute("CREATE FORCE TRIGGER trg_facility_rental_refund_income AFTER UPDATE ON facility_rental_refund "
                        + "FOR EACH ROW CALL \"ips.clubmanagement.db.trigger.income.FacilityRentalRefundTrigger\"");
            }

            LegacyTriggerMigration.migrate(conn);
            LegacyTriggerMigration.migrate(conn);

            assertEquals(4, count(conn, "SELECT COUNT(DISTINCT TRIGGER_NAME) FROM INFORMATION_SCHEMA.TRIGGERS "
                    + "WHERE TRIGGER_SCHEMA = CURRENT_SCHEMA() AND JAVA_CLASS LIKE 'clubmanagement.db.trigger.income.%'"));
            assertEquals(1, count(conn, "SELECT COUNT(*) FROM club_member WHERE id = 1"));
            try (var statement = conn.createStatement()) {
                statement.execute("INSERT INTO voucher_purchase(member_id, subtotal, total_paid) VALUES (1, 10, 10)");
            }
            assertEquals(1, count(conn, "SELECT COUNT(*) FROM foreseen_income WHERE type = 'VOUCHER_PURCHASE'"));
            assertEquals(1, count(conn, "SELECT COUNT(*) FROM made_income WHERE made_income = 10"));
        }
    }

    @Test
    void leavesOtherTriggerImplementationsUntouched() throws Exception {
        try (Connection conn = database()) {
            try (var statement = conn.createStatement()) {
                statement.execute("CREATE FORCE TRIGGER trg_receipt AFTER INSERT ON receipt "
                        + "FOR EACH ROW CALL \"other.ReceiptTrigger\"");
            }

            LegacyTriggerMigration.migrate(conn);

            assertEquals(1, count(conn, "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TRIGGERS "
                    + "WHERE TRIGGER_NAME = 'TRG_RECEIPT' AND JAVA_CLASS = 'other.ReceiptTrigger'"));
        }
    }

    @Test
    void restoresLegacyTriggerIfReplacementFails() throws Exception {
        try (Connection conn = database()) {
            try (var statement = conn.createStatement()) {
                statement.execute("CREATE FORCE TRIGGER trg_receipt AFTER INSERT, UPDATE ON receipt "
                        + "FOR EACH ROW CALL \"ips.clubmanagement.db.trigger.income.ReceiptTrigger\"");
            }
            Connection connection = spy(conn);
            var statement = spy(conn.createStatement());
            doReturn(statement).when(connection).createStatement();
            doThrow(new SQLException("Error al crear el trigger"))
                    .when(statement).execute(startsWith("CREATE TRIGGER TRG_RECEIPT"));

            assertThrows(SQLException.class, () -> LegacyTriggerMigration.migrate(connection));

            assertEquals(1, count(conn, "SELECT COUNT(DISTINCT TRIGGER_NAME) FROM INFORMATION_SCHEMA.TRIGGERS "
                    + "WHERE TRIGGER_NAME = 'TRG_RECEIPT' "
                    + "AND JAVA_CLASS = 'ips.clubmanagement.db.trigger.income.ReceiptTrigger'"));
        }
    }

    private Connection database() throws Exception {
        Connection conn = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL");
        try (var reset = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reset);
        }
        return conn;
    }

    private int count(Connection conn, String sql) throws SQLException {
        try (var statement = conn.createStatement(); var rows = statement.executeQuery(sql)) {
            rows.next();
            return rows.getInt(1);
        }
    }
}
