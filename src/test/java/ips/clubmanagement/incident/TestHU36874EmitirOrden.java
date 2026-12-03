package ips.clubmanagement.incident;

import ips.clubmanagement.model.service.incident.commands.IssueRepairOrder;
import ips.clubmanagement.model.service.incident.commands.ExtendRepairOrder;
import ips.clubmanagement.model.service.incident.commands.FindOpenRepairOrders;
import ips.clubmanagement.model.service.incident.commands.RepairSchedule;
import ips.clubmanagement.model.service.incident.commands.CloseRepairOrder;
import ips.clubmanagement.model.service.incident.commands.ResolveDueRepairOrders;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.AppDatabase;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLTimeoutException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

class TestHU36874EmitirOrden {
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL";
    private Connection conn;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(url);
        try (var reader = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"));
             var sql = conn.createStatement()) {
            RunScript.execute(conn, reader);
            sql.executeUpdate("INSERT INTO team (id,name) VALUES (1,'Equipo')");
            sql.executeUpdate("INSERT INTO facility (id,name,type,team_id) VALUES (1,'Piscina','POOL',1)");
            sql.executeUpdate("INSERT INTO employee (id,name,role) VALUES (1,'Ana','EMPLOYEE'),(2,'Bruno','EMPLOYEE')");
            sql.executeUpdate("""
                    INSERT INTO incident (id, facility_id, creator_id, assignee_id, type, status, description, created_at)
                    SELECT id, 1, 2, 1, 'FACILITIES', status, 'Fuga', CURRENT_TIMESTAMP
                    FROM (VALUES (1,'ASSIGNED'),(2,'PENDING_REPLY'),(3,'OPEN'),(4,'CLOSED')) i(id,status)
                    """);
        }
        conn.setAutoCommit(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        conn.close();
    }

    @ParameterizedTest
    @CsvSource({
            "2026-11-23T09:00,2.50,2026-11-23T11:30",
            "2026-11-23T19:00,2,2026-11-24T09:00",
            "2026-11-28T19:00,2,2026-11-30T09:00",
            "2026-11-29T10:00,1,2026-11-30T09:00",
            "2026-11-23T06:00,1,2026-11-23T09:00",
            "2026-11-23T20:00,1,2026-11-24T09:00",
            "2026-11-23T08:00,72,2026-11-28T20:00",
            "2026-11-23T08:00,72.01,2026-11-30T08:00:36"
    })
    void calculatesEndDuringOpeningHours(LocalDateTime start, BigDecimal hours, LocalDateTime end) {
        assertEquals(end, RepairSchedule.estimatedEnd(start, hours));
    }

    @Test
    void savesStartAndUpdatesEstimatedEndOnExtension() throws Exception {
        var start = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).atTime(19, 0);
        int id = new IssueRepairOrder(1, 1, start, new BigDecimal("2")).execute(conn);
        try (var sql = conn.prepareStatement("SELECT starts_at, estimated_end_at FROM repair_order WHERE id=?")) {
            sql.setInt(1, id);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertEquals(start, row.getTimestamp(1).toLocalDateTime());
                assertEquals(start.toLocalDate().plusDays(2).atTime(9, 0), row.getTimestamp(2).toLocalDateTime());
            }
            new ExtendRepairOrder(id, 1, new BigDecimal("1.50")).execute(conn);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertEquals(start.toLocalDate().plusDays(2).atTime(10, 30), row.getTimestamp(2).toLocalDateTime());
            }
        }
    }

    @Test
    void rejectsPastOrCurrentStart() throws Exception {
        assertThrows(IllegalArgumentException.class,
                () -> new IssueRepairOrder(1, 1, LocalDateTime.now().minusSeconds(1), BigDecimal.ONE));
        assertThrows(IllegalArgumentException.class,
                () -> new IssueRepairOrder(1, 1, LocalDateTime.now(), BigDecimal.ONE));
        assertNoOrders();
    }

    @Test
    void rejectsSecondOpenOrderButAllowsAnotherAfterClosure() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        int first = new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(conn);
        assertThrows(IllegalStateException.class,
                () -> new IssueRepairOrder(1, 1, start.plusDays(1), BigDecimal.ONE).execute(conn));
        new CloseRepairOrder(first, 1).execute(conn);
        int next = new IssueRepairOrder(1, 1, start.plusDays(1), BigDecimal.ONE).execute(conn);
        assertNotEquals(first, next);
    }

    @Test
    void databaseAlsoRejectsTwoOpenOrdersForAnIncident() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        int first = new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(conn);
        var orders = Factories.persistence.createRepairOrderGateway();
        assertThrows(PersistenceException.class, () -> orders.add(1, 1, start.plusDays(1),
                start.plusDays(1).plusHours(1), BigDecimal.ONE, conn));
        new CloseRepairOrder(first, 1).execute(conn);
        int second = orders.add(1, 1, start.plusDays(1), start.plusDays(1).plusHours(1), BigDecimal.ONE, conn);
        new CloseRepairOrder(second, 1).execute(conn);
        assertTrue(orders.add(1, 1, start.plusDays(2), start.plusDays(2).plusHours(1), BigDecimal.ONE, conn) > 0);
    }

    @Test
    void simultaneousIssuanceCannotCreateTwoOpenOrders() throws Exception {
        conn.commit();
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(conn);
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            other.setAutoCommit(false);
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(PersistenceException.class,
                    () -> new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(other));
            other.rollback();
            conn.commit();
            assertThrows(IllegalStateException.class,
                    () -> new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(other));
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM repair_order WHERE incident_id=1 AND status='OPEN'")) {
                assertTrue(rows.next());
                assertEquals(1, rows.getInt(1));
            }
        }
    }

    @Test
    void reassignmentTransfersPermissionToExtendAndClose() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        assertThrows(IllegalArgumentException.class, () -> new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn));
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(orderId, 2).execute(conn));
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE incident SET assignee_id=2 WHERE id=1");
        }
        assertThrows(IllegalArgumentException.class, () -> new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn));
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(orderId, 1).execute(conn));
        new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn);
        new CloseRepairOrder(orderId, 2).execute(conn);
        try (var sql = conn.prepareStatement("SELECT created_by_employee_id, status FROM repair_order WHERE id=?")) {
            sql.setInt(1, orderId);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertEquals(1, row.getInt(1));
                assertEquals("CLOSED", row.getString(2));
            }
        }
    }

    @Test
    void extendingLocksTheCurrentAssignment() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        conn.commit();
        new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn);
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(SQLTimeoutException.class, () -> sql.executeUpdate("UPDATE incident SET assignee_id=2 WHERE id=1"));
            conn.commit();
            assertEquals(1, sql.executeUpdate("UPDATE incident SET assignee_id=2 WHERE id=1"));
        }
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(orderId, 1).execute(conn));
        new CloseRepairOrder(orderId, 2).execute(conn);
    }

    @Test
    void waitsForConcurrentReassignmentBeforeAuthorizingExtension() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        conn.commit();
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            other.setAutoCommit(false);
            sql.executeUpdate("UPDATE incident SET assignee_id=2 WHERE id=1");
            try (var local = conn.createStatement()) {
                local.execute("SET LOCK_TIMEOUT 150");
            }
            assertThrows(PersistenceException.class, () -> new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn));
            conn.rollback();
            other.commit();
        }
        assertThrows(IllegalArgumentException.class, () -> new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn));
        new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn);
    }

    @Test
    void serviceEnforcesRulesAndCommitsTheValidLifecycle() throws Exception {
        conn.commit();
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            var service = Factories.service.forIncident();
            int orderId = service.issueRepairOrder(1, 1, start, BigDecimal.ONE);
            assertThrows(IllegalStateException.class,
                    () -> service.issueRepairOrder(1, 1, start.plusDays(1), BigDecimal.ONE));
            assertThrows(IllegalArgumentException.class,
                    () -> service.extendRepairOrder(orderId, 2, BigDecimal.ONE));
            service.extendRepairOrder(orderId, 1, BigDecimal.ONE);
            service.closeRepairOrder(orderId, 1);
            assertTrue(service.findOpenRepairOrders(1, 1).isEmpty());
        }
        try (var sql = conn.createStatement();
             var rows = sql.executeQuery("SELECT COUNT(*) FROM repair_order_extension")) {
            assertTrue(rows.next());
            assertEquals(1, rows.getInt(1));
        }
    }

    @Test
    void closingOneOrderKeepsAnotherOrderOnTheSameFacilityOpen() throws Exception {
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        int first = new IssueRepairOrder(1, 1, start, BigDecimal.ONE).execute(conn);
        int second = new IssueRepairOrder(2, 1, start, BigDecimal.ONE).execute(conn);
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(first, 2).execute(conn));
        new CloseRepairOrder(first, 1).execute(conn);
        var orders = Factories.persistence.createRepairOrderGateway();
        assertTrue(orders.hasOverlappingForFacility(1, start, start.plusMinutes(1), conn));
        assertEquals("CLOSED", orders.lockStatus(first, conn));
        assertThrows(IllegalStateException.class, () -> new CloseRepairOrder(first, 1).execute(conn));
        new CloseRepairOrder(second, 1).execute(conn);
        assertFalse(orders.hasOverlappingForFacility(1, start, start.plusMinutes(1), conn));
    }

    @Test
    void rejectsClosingForUnknownEmployeeOrOrder() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(orderId, 99).execute(conn));
        assertThrows(IllegalArgumentException.class, () -> new CloseRepairOrder(99, 1).execute(conn));
        assertEquals("OPEN", Factories.persistence.createRepairOrderGateway().lockStatus(orderId, conn));
    }

    @Test
    void automaticallyClosesOnlyDueOrdersAndIsIdempotent() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(7);
        int due = new IssueRepairOrder(1, 1, future, BigDecimal.ONE).execute(conn);
        int notDue = new IssueRepairOrder(2, 1, future, BigDecimal.ONE).execute(conn);
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE repair_order SET estimated_end_at=DATEADD('SECOND', -1, CURRENT_TIMESTAMP) WHERE id=" + due);
        }
        assertEquals(1, new ResolveDueRepairOrders().execute(conn));
        assertEquals(0, new ResolveDueRepairOrders().execute(conn));
        var orders = Factories.persistence.createRepairOrderGateway();
        assertEquals("CLOSED", orders.lockStatus(due, conn));
        assertEquals("OPEN", orders.lockStatus(notDue, conn));
        try (var sql = conn.prepareStatement("SELECT completed_at FROM repair_order WHERE id=?")) {
            sql.setInt(1, due);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertNotNull(row.getTimestamp(1));
            }
        }
    }

    @Test
    void automaticClosureRecalculatesMissingLegacyDeadline() throws Exception {
        LocalDateTime oldStart = LocalDateTime.now().minusWeeks(5);
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        try (var sql = conn.prepareStatement("UPDATE repair_order SET starts_at=?, estimated_end_at=NULL WHERE id=?")) {
            sql.setObject(1, oldStart);
            sql.setInt(2, orderId);
            sql.executeUpdate();
        }
        assertEquals(1, new ResolveDueRepairOrders().execute(conn));
        try (var sql = conn.prepareStatement("SELECT estimated_end_at, status FROM repair_order WHERE id=?")) {
            sql.setInt(1, orderId);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertNotNull(row.getTimestamp(1));
                assertEquals("CLOSED", row.getString(2));
            }
        }
    }

    @Test
    void aDeadlineExtendedAfterBeingSelectedIsNotClosed() throws Exception {
        LocalDateTime future = LocalDateTime.now().plusDays(7);
        int orderId = new IssueRepairOrder(1, 1, future, BigDecimal.ONE).execute(conn);
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE repair_order SET estimated_end_at=DATEADD('SECOND', -1, CURRENT_TIMESTAMP) WHERE id=" + orderId);
        }
        var orders = Factories.persistence.createRepairOrderGateway();
        assertTrue(orders.findDue(conn).stream().anyMatch(order -> order.id() == orderId));
        new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn);
        assertEquals(0, orders.closeIfDue(orderId, conn));
        assertEquals("OPEN", orders.lockStatus(orderId, conn));
    }

    @Test
    void automaticClosureWaitsForFacilityLock() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE repair_order SET estimated_end_at=DATEADD('SECOND', -1, CURRENT_TIMESTAMP) WHERE id=" + orderId);
        }
        conn.commit();
        assertTrue(Factories.persistence.createCourseGateway().lockFacility(1, conn));
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            other.setAutoCommit(false);
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(PersistenceException.class, () -> new ResolveDueRepairOrders().execute(other));
            other.rollback();
            conn.commit();
            assertEquals(1, new ResolveDueRepairOrders().execute(other));
            other.commit();
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void issuesAnOpenOrderForTheAffectedFacility(int incidentId) throws Exception {
        int id = new IssueRepairOrder(incidentId, 1, new BigDecimal("2.75")).execute(conn);
        try (var sql = conn.prepareStatement("""
                SELECT ro.*, i.facility_id FROM repair_order ro JOIN incident i ON i.id=ro.incident_id
                WHERE ro.id=? AND ro.status='OPEN'
                """)) {
            sql.setInt(1, id);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertEquals(incidentId, row.getInt("incident_id"));
                assertEquals(1, row.getInt("facility_id"));
                assertEquals(1, row.getInt("created_by_employee_id"));
                assertEquals(new BigDecimal("2.75"), row.getBigDecimal("estimated_person_hours"));
                assertNotNull(row.getTimestamp("created_at"));
                assertNull(row.getTimestamp("completed_at"));
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"1,2", "99,1"})
    void rejectsMissingOrUnassignedIncident(int incidentId, int employeeId) throws Exception {
        var order = new IssueRepairOrder(incidentId, employeeId, BigDecimal.ONE);
        assertThrows(IllegalArgumentException.class, () -> order.execute(conn));
        assertNoOrders();
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void rejectsIneligibleStatus(int incidentId) throws Exception {
        var order = new IssueRepairOrder(incidentId, 1, BigDecimal.ONE);
        assertThrows(IllegalStateException.class, () -> order.execute(conn));
        assertNoOrders();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "0.001", "100000000"})
    void rejectsInvalidEstimate(BigDecimal hours) throws Exception {
        assertThrows(IllegalArgumentException.class, () -> new IssueRepairOrder(1, 1, hours).execute(conn));
        assertNoOrders();
    }

    @Test
    void recordsExtensionsAndPreservesInitialEstimate() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, new BigDecimal("2.75")).execute(conn);
        int first = new ExtendRepairOrder(orderId, 1, new BigDecimal("1.50")).execute(conn);
        int second = new ExtendRepairOrder(orderId, 1, new BigDecimal("0.25")).execute(conn);
        assertNotEquals(first, second);
        var orders = new FindOpenRepairOrders(1, 1).execute(conn);
        assertEquals(1, orders.size());
        assertEquals(orderId, orders.get(0).id());
        assertEquals(0, new BigDecimal("4.50").compareTo(orders.get(0).estimatedPersonHours()));
        assertNotNull(orders.get(0).startsAt());
        assertNotNull(orders.get(0).estimatedEndAt());
        assertTrue(new FindOpenRepairOrders(2, 1).execute(conn).isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new FindOpenRepairOrders(1, 2).execute(conn));
        try (var sql = conn.prepareStatement("""
                SELECT ro.estimated_person_hours, COUNT(e.id), SUM(e.additional_person_hours)
                FROM repair_order ro JOIN repair_order_extension e ON e.repair_order_id=ro.id
                WHERE ro.id=? GROUP BY ro.estimated_person_hours
                """)) {
            sql.setInt(1, orderId);
            try (var row = sql.executeQuery()) {
                assertTrue(row.next());
                assertEquals(new BigDecimal("2.75"), row.getBigDecimal(1));
                assertEquals(2, row.getInt(2));
                assertEquals(new BigDecimal("1.75"), row.getBigDecimal(3));
            }
        }
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "0.001", "100000000"})
    void rejectsInvalidExtensionHours(BigDecimal hours) {
        assertThrows(IllegalArgumentException.class, () -> new ExtendRepairOrder(1, 1, hours));
    }

    @Test
    void rejectsExtensionOfMissingOrClosedOrder() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> new ExtendRepairOrder(99, 1, BigDecimal.ONE).execute(conn));
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=" + orderId);
        }
        assertThrows(IllegalStateException.class, () -> new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn));
        try (var sql = conn.createStatement(); var rows = sql.executeQuery("SELECT id FROM repair_order_extension")) {
            assertFalse(rows.next());
        }
    }

    @Test
    void locksOrderWhileExtendingIt() throws Exception {
        int orderId = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        conn.commit();
        new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn);
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            other.setAutoCommit(false);
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(SQLTimeoutException.class, () -> sql.executeUpdate(
                    "UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=" + orderId));
            assertThrows(PersistenceException.class,
                    () -> Factories.persistence.createCourseGateway().lockFacility(1, other));
            other.rollback();
            conn.commit();
            assertEquals(1, sql.executeUpdate(
                    "UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=" + orderId));
            other.commit();
        }
        assertThrows(IllegalStateException.class, () -> new ExtendRepairOrder(orderId, 1, BigDecimal.ONE).execute(conn));
    }

    @Test
    void findsActiveOrdersOnlyForTheirFacility() throws Exception {
        var orders = Factories.persistence.createRepairOrderGateway();
        assertFalse(orders.hasActiveForFacility(1, conn));
        int first = new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        int second = new IssueRepairOrder(2, 1, BigDecimal.ONE).execute(conn);
        assertTrue(orders.hasActiveForFacility(1, conn));
        assertFalse(orders.hasActiveForFacility(99, conn));
        try (var sql = conn.createStatement()) {
            sql.executeUpdate("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=" + first);
            assertTrue(orders.hasActiveForFacility(1, conn));
            sql.executeUpdate("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=" + second);
        }
        assertFalse(orders.hasActiveForFacility(1, conn));
    }

    @Test
    void locksTheSameFacilityAsReservationsAndCourses() throws Exception {
        var order = new IssueRepairOrder(1, 1, BigDecimal.ONE);
        order.execute(conn);
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            other.setAutoCommit(false);
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(PersistenceException.class,
                    () -> Factories.persistence.createCourseGateway().lockFacility(1, other));
            assertThrows(PersistenceException.class,
                    () -> Factories.persistence.createReservationGateway().lockForBooking(1, java.util.List.of(), other));
            conn.commit();
            assertTrue(Factories.persistence.createCourseGateway().lockFacility(1, other));
        }
    }

    @Test
    void waitsForTheFacilityBeforeIssuingAnOrder() throws Exception {
        try (Connection other = DriverManager.getConnection(url); Statement sql = conn.createStatement()) {
            other.setAutoCommit(false);
            assertTrue(Factories.persistence.createCourseGateway().lockFacility(1, other));
            sql.execute("SET LOCK_TIMEOUT 150");
            assertThrows(PersistenceException.class,
                    () -> new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn));
            assertNoOrders();
            other.commit();
            new IssueRepairOrder(1, 1, BigDecimal.ONE).execute(conn);
        }
    }

    @Test
    void protectsIssuanceAgainstConcurrentReassignment() throws Exception {
        var order = new IssueRepairOrder(1, 1, BigDecimal.ONE);
        order.execute(conn);
        try (Connection other = DriverManager.getConnection(url); Statement sql = other.createStatement()) {
            sql.execute("SET LOCK_TIMEOUT 150");
            String reassign = "UPDATE incident SET assignee_id=2 WHERE id=1";
            assertThrows(SQLTimeoutException.class, () -> sql.executeUpdate(reassign));
            conn.rollback();
            assertEquals(1, sql.executeUpdate(reassign));
        }
        assertThrows(IllegalArgumentException.class, () -> order.execute(conn));
        assertNoOrders();
    }

    private void assertNoOrders() throws Exception {
        try (var sql = conn.createStatement(); var rows = sql.executeQuery("SELECT id FROM repair_order")) {
            assertFalse(rows.next());
        }
    }
}
