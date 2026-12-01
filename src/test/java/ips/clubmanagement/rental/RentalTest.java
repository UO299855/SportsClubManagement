package ips.clubmanagement.rental;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
import ips.clubmanagement.model.service.incident.commands.IssueRepairOrder;
import ips.clubmanagement.model.service.incident.commands.CloseRepairOrder;
import ips.clubmanagement.model.service.incident.commands.ExtendRepairOrder;
import ips.clubmanagement.model.service.income.impl.commands.FindInInterval;
import ips.clubmanagement.model.entity.income.IncomeType;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.rental.RentalService.ExternalCustomerData;
import ips.clubmanagement.model.service.rental.RentalService.RentalRequest;
import ips.clubmanagement.model.service.rental.commands.CreateExternalCustomer;
import ips.clubmanagement.model.service.rental.commands.CreateRental;
import ips.clubmanagement.model.service.rental.commands.CancelRental;
import ips.clubmanagement.model.service.rental.commands.ApproveRentalRefund;
import ips.clubmanagement.model.service.rental.commands.InspectRental;
import ips.clubmanagement.model.service.rental.commands.MarkPendingInspections;
import ips.clubmanagement.model.service.rental.commands.PreviewRental;
import ips.clubmanagement.model.service.reservation.impl.commands.CreateReservation;
import ips.clubmanagement.model.service.reservation.impl.commands.IsTimeSlotFree;
import ips.clubmanagement.model.service.voucher.commands.PurchaseVouchers;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

class RentalTest {

    private static final int FACILITY_ID = 150;
    private static final int ADMIN_ID = 10;
    private static final int TRAINER_ID = 11;

    private final LocalDate rentalDate = LocalDate.now().plusWeeks(3)
            .with(java.time.temporal.TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL";
    private Connection conn;
    private int customerId;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(url);
        script("reset");
        script("triggers");
        conn.setAutoCommit(false);

        sql("INSERT INTO team(id, name) VALUES (1, 'Equipo')");
        sql("INSERT INTO facility(id, name, type, capacity, team_id) "
                + "VALUES (?, 'Piscina', 'POOL', 10, 1)", FACILITY_ID);
        sql("INSERT INTO employee(id, name, role, is_active, team_id) VALUES "
                + "(?, 'Administradora', 'ADMIN', TRUE, 1), "
                + "(?, 'Entrenador', 'TRAINER', TRUE, 1)", ADMIN_ID, TRAINER_ID);
        sql("INSERT INTO schedule(employee_id, start_date, end_date, shift_type, monday_start) "
                        + "VALUES (?, ?, ?, 'FULL_TIME', TIME '08:00:00')",
                TRAINER_ID, rentalDate.minusDays(1), rentalDate.plusMonths(2));

        sql("INSERT INTO voucher_type(id, name, facility_type, price, included_uses) "
                + "VALUES (1, 'Bono piscina', 'POOL', 20, 10)");
        for (int memberId = 1; memberId <= 3; memberId++) {
            sql("INSERT INTO club_member(id, name, birth_date) "
                    + "VALUES (?, 'Socio', DATE '1990-01-01')", memberId);
            new PurchaseVouchers(memberId, Map.of(1, 1)).execute(conn);
        }

        customerId = new CreateExternalCustomer(new ExternalCustomerData(
                "Empresa de prueba", "B12345678", "contacto@empresa.es", "600123456"
        )).execute(conn);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null) {
            conn.close();
        }
    }

    @Test
    void creatingRentalCancelsAndCompensatesAllAffectedParticipants() throws Exception {
        int firstReservationId = book(rentalDate.atTime(10, 0), 1);
        int secondReservationId = book(rentalDate.atTime(10, 0), 2);

        int rentalId = createRental(rentalDate);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'CONFIRMED' AND usage_price = 608.00 "
                + "AND compensation_amount = 8.00 AND deposit_status = 'CHARGED'", rentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id IN (?, ?)",
                firstReservationId, secondReservationId));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use "
                + "WHERE reservation_id IN (?, ?) AND refunded_at IS NOT NULL", firstReservationId, secondReservationId));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation "
                        + "WHERE facility_rental_id = ? AND reason = 'THIRD_PARTY' AND status = 'COMPLETED'",
                rentalId));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_compensation vc "
                + "JOIN reservation_cancellation rc ON rc.id = vc.cancellation_id "
                + "WHERE rc.facility_rental_id = ?", rentalId));
    }

    @Test
    void activeRentalBlocksReservationsForTheWholeDay() throws Exception {
        createRental(rentalDate);

        assertFalse(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(10, 0), 1).execute(conn));
        assertFalse(new PreviewRental(FACILITY_ID, rentalDate).execute(conn).canCreate());
        assertThrows(BusinessException.class, () -> book(rentalDate.atTime(10, 0), 3));
    }

    @Test
    void existingCourseAndRepairPreventRentalCreation() throws Exception {
        new CreateCourse(course(rentalDate)).execute(conn);
        assertThrows(BusinessException.class, () -> createRental(rentalDate));

        LocalDate repairDate = rentalDate.plusWeeks(1);
        issueRepair(repairDate);
        assertThrows(BusinessException.class, () -> createRental(repairDate));
    }

    @Test
    void cancelledCourseSessionDoesNotBlockRentalAfterRepairIsClosed() throws Exception {
        new CreateCourse(course(rentalDate)).execute(conn);
        int repairId = issueRepair(rentalDate);
        sql("UPDATE repair_order SET completed_at = CURRENT_TIMESTAMP WHERE id = ?", repairId);

        assertTrue(new PreviewRental(FACILITY_ID, rentalDate).execute(conn).canCreate());
        assertTrue(createRental(rentalDate) > 0);
    }

    @Test
    void creatingCourseCancelsOverlappingRental() throws Exception {
        int rentalId = createRental(rentalDate);

        new CreateCourse(course(rentalDate)).execute(conn);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'CANCELLED' AND cancellation_reason = 'CURSO' "
                + "AND cancellation_reference_id IS NOT NULL", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME WHERE type = 'THIRD_PARTY_RENTAL' AND entity_id = ?", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? "
                + "AND usage_amount = 600 AND deposit_amount = 300 AND approved_at IS NULL", rentalId));
        new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn);
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
    }

    @Test
    void issuingRepairCancelsOverlappingRental() throws Exception {
        int rentalId = createRental(rentalDate);

        issueRepair(rentalDate);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'CANCELLED' AND cancellation_reason = 'OBRA' "
                + "AND cancellation_reference_id IS NOT NULL", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund "
                + "WHERE rental_id = ? AND deposit_amount = 300 AND approved_at IS NULL", rentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id=m.foreseen_income_id "
                + "WHERE f.type='THIRD_PARTY_RENTAL' AND f.entity_id=? AND m.made_income < 0", rentalId));
    }

    @Test
    void extendingRepairCancelsOnlyNewlyAffectedRental() throws Exception {
        int rentalId = createRental(rentalDate);
        int laterRentalId = createRental(rentalDate.plusWeeks(1));
        int repairId = issueRepair(rentalDate.minusDays(2));

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CONFIRMED'", rentalId));
        new ExtendRepairOrder(repairId, ADMIN_ID, new BigDecimal("10.00")).execute(conn);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CANCELLED' "
                + "AND cancellation_reason = 'OBRA' AND cancellation_reference_id = ?", rentalId, repairId));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CONFIRMED'", laterRentalId));
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME WHERE type = 'THIRD_PARTY_RENTAL' AND entity_id = ?", laterRentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id=m.foreseen_income_id "
                + "WHERE f.type='THIRD_PARTY_RENTAL' AND f.entity_id=?", laterRentalId));
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "NOT_CHARGED"})
    void repairRefundsRentalAndCompensationWithoutRefundingUnchargedDeposit(String depositStatus) throws Exception {
        book(rentalDate.atTime(10, 0), 1);
        book(rentalDate.atTime(10, 0), 2);
        int rentalId = createRental(rentalDate);
        sql("UPDATE facility_rental SET deposit_status = ? WHERE id = ?", depositStatus, rentalId);

        int repairId = issueRepair(rentalDate);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CANCELLED' "
                + "AND deposit_status = 'NOT_CHARGED' AND cancellation_reference_id = ?", rentalId, repairId));
        assertRentalMovements(rentalId, new BigDecimal("608.00"), BigDecimal.ZERO);
        var audited = new FindInInterval(LocalDate.now(), LocalDate.now()).execute(conn).stream()
                .filter(income -> income.type() == IncomeType.THIRD_PARTY_RENTAL && income.entityId() == rentalId)
                .findFirst().orElseThrow();
        assertEquals(0, audited.amount().compareTo(new BigDecimal("600.00")));
        assertEquals(3, audited.incomeMade().size());
        assertEquals(0, audited.incomeMade().stream().map(movement -> movement.madeIncome())
                .reduce(BigDecimal.ZERO, BigDecimal::add).compareTo(BigDecimal.ZERO));
        new CancelRental(rentalId, RentalCancellationReason.OBRA, repairId).execute(conn);
        assertRentalMovements(rentalId, new BigDecimal("608.00"), BigDecimal.ZERO);
        assertThrows(BusinessException.class, () -> new InspectRental(rentalId, false, ADMIN_ID).execute(conn));
    }

    @Test
    void repairRefundsChargedDepositExactlyOnce() throws Exception {
        int rentalId = createRental(rentalDate);
        sql("UPDATE facility_rental SET deposit_status = 'CHARGED' WHERE id = ?", rentalId);

        int repairId = issueRepair(rentalDate);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CANCELLED' "
                + "AND deposit_status = 'CHARGED'", rentalId));
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
        new CancelRental(rentalId, RentalCancellationReason.OBRA, repairId).execute(conn);
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
    }

    @Test
    void refundRequiresAnActiveAdministratorAndCannotBeApprovedTwice() throws Exception {
        int rentalId = createRental(rentalDate);
        int repairId = issueRepair(rentalDate);
        var pending = new ips.clubmanagement.model.service.rental.commands.FindPendingRentalRefunds().execute(conn);
        assertEquals(1, pending.size());
        assertEquals(rentalId, pending.get(0).rentalId());
        assertEquals(RentalCancellationReason.OBRA, pending.get(0).cancellationReason());
        assertEquals(repairId, pending.get(0).cancellationReferenceId());
        assertThrows(BusinessException.class, () -> new ApproveRentalRefund(rentalId, TRAINER_ID).execute(conn));
        assertEquals(0, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id=m.foreseen_income_id "
                + "WHERE f.type='THIRD_PARTY_RENTAL' AND f.entity_id=? AND m.made_income < 0", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? AND approved_at IS NULL", rentalId));
        var beforeApproval = Factories.persistence.createFacilityRentalGateway().findById(rentalId, conn).orElseThrow();
        assertNotNull(beforeApproval.refundRequestedAt());
        assertNull(beforeApproval.refundApprovedAt());
        sql("UPDATE employee SET is_active = FALSE WHERE id = ?", ADMIN_ID);
        assertThrows(BusinessException.class, () -> new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn));
        sql("UPDATE employee SET is_active = TRUE WHERE id = ?", ADMIN_ID);
        new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? "
                + "AND approved_at IS NOT NULL AND approved_by_employee_id = ?", rentalId, ADMIN_ID));
        assertNotNull(Factories.persistence.createFacilityRentalGateway().findById(rentalId, conn)
                .orElseThrow().refundApprovedAt());
        assertThrows(BusinessException.class, () -> new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn));
        new CancelRental(rentalId, RentalCancellationReason.OBRA, repairId).execute(conn);
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
    }

    @Test
    void failedApprovalLeavesRefundPendingAndDoesNotCreateMovements() throws Exception {
        int rentalId = createRental(rentalDate);
        issueRepair(rentalDate);
        sql("ALTER TABLE MADE_INCOME ADD CONSTRAINT test_approval_failure CHECK (made_income >= 0)");
        conn.commit();
        assertThrows(ips.clubmanagement.db.exception.PersistenceException.class,
                () -> new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn));
        conn.rollback();
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? "
                + "AND approved_at IS NULL AND approved_by_employee_id IS NULL", rentalId));
        assertNoRefundMovements(rentalId);
    }

    @Test
    void simultaneousApprovalsCannotDuplicateMovements() throws Exception {
        int rentalId = createRental(rentalDate);
        issueRepair(rentalDate);
        conn.commit();
        new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn);
        try (Connection other = DriverManager.getConnection(url); var statement = other.createStatement()) {
            other.setAutoCommit(false);
            statement.execute("SET LOCK_TIMEOUT 150");
            assertThrows(ips.clubmanagement.db.exception.PersistenceException.class,
                    () -> new ApproveRentalRefund(rentalId, ADMIN_ID).execute(other));
            other.rollback();
            conn.commit();
            assertThrows(BusinessException.class, () -> new ApproveRentalRefund(rentalId, ADMIN_ID).execute(other));
        }
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
    }

    @Test
    void serviceRollsBackApprovalWhenMovementFails() throws Exception {
        int rentalId = createRental(rentalDate);
        issueRepair(rentalDate);
        sql("ALTER TABLE MADE_INCOME ADD CONSTRAINT test_approval_failure CHECK (made_income >= 0)");
        conn.commit();
        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            assertThrows(BusinessException.class,
                    () -> Factories.service.createRentalService().approveRefund(rentalId, ADMIN_ID));
        }
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? AND approved_at IS NULL", rentalId));
        assertNoRefundMovements(rentalId);
    }

    @Test
    void extensionRefundsRentalWithChargedDeposit() throws Exception {
        int rentalId = createRental(rentalDate);
        sql("UPDATE facility_rental SET deposit_status = 'CHARGED' WHERE id = ?", rentalId);
        int repairId = issueRepair(rentalDate.minusDays(2));

        new ExtendRepairOrder(repairId, ADMIN_ID, new BigDecimal("10.00")).execute(conn);
        new ExtendRepairOrder(repairId, ADMIN_ID, BigDecimal.ONE).execute(conn);

        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CANCELLED' "
                + "AND cancellation_reference_id = ?", rentalId, repairId));
    }

    @Test
    void concurrentCancellationsCannotDuplicateRefund() throws Exception {
        int rentalId = createRental(rentalDate);
        conn.commit();
        new CancelRental(rentalId, RentalCancellationReason.OBRA, 1).execute(conn);
        try (Connection other = DriverManager.getConnection(url); var statement = other.createStatement()) {
            other.setAutoCommit(false);
            statement.execute("SET LOCK_TIMEOUT 150");
            assertThrows(ips.clubmanagement.db.exception.PersistenceException.class,
                    () -> new CancelRental(rentalId, RentalCancellationReason.OBRA, 1).execute(other));
            other.rollback();
            conn.commit();
            new CancelRental(rentalId, RentalCancellationReason.OBRA, 1).execute(other);
            other.commit();
        }
        assertRentalMovements(rentalId, new BigDecimal("600.00"), new BigDecimal("300.00"));
    }

    @Test
    void issuingRepairRollsBackWhenRentalRefundFails() throws Exception {
        int rentalId = createRental(rentalDate);
        sql("ALTER TABLE facility_rental_refund ADD CONSTRAINT test_refund_failure CHECK (usage_amount = 0)");
        conn.commit();

        assertThrows(ips.clubmanagement.db.exception.PersistenceException.class, () -> issueRepair(rentalDate));
        conn.rollback();

        assertEquals(0, count("SELECT COUNT(*) FROM repair_order"));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CONFIRMED' "
                + "AND deposit_status = 'CHARGED'", rentalId));
        assertNoRentalMovements(rentalId);
    }

    @Test
    void extendingRepairRollsBackWhenRentalRefundFails() throws Exception {
        int rentalId = createRental(rentalDate);
        int repairId = issueRepair(rentalDate.minusDays(2));
        sql("ALTER TABLE facility_rental_refund ADD CONSTRAINT test_refund_failure CHECK (usage_amount = 0)");
        conn.commit();

        assertThrows(ips.clubmanagement.db.exception.PersistenceException.class,
                () -> new ExtendRepairOrder(repairId, ADMIN_ID, new BigDecimal("10.00")).execute(conn));
        conn.rollback();

        assertEquals(0, count("SELECT COUNT(*) FROM repair_order_extension WHERE repair_order_id = ?", repairId));
        assertEquals(1, count("SELECT COUNT(*) FROM repair_order WHERE id = ? AND estimated_end_at = ?",
                repairId, rentalDate.minusDays(2).atTime(11, 0)));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CONFIRMED'", rentalId));
        assertNoRentalMovements(rentalId);
    }

    @Test
    void extendingRepairRollsBackEarlierRefundWhenLaterRefundFails() throws Exception {
        int firstRental = createRental(rentalDate);
        book(rentalDate.plusDays(1).atTime(10, 0), 1);
        int secondRental = createRental(rentalDate.plusDays(1));
        int repairId = issueRepair(rentalDate.minusDays(2));
        sql("ALTER TABLE facility_rental_refund ADD CONSTRAINT test_later_refund_failure CHECK (usage_amount <> 604)");
        conn.commit();

        assertThrows(ips.clubmanagement.db.exception.PersistenceException.class,
                () -> new ExtendRepairOrder(repairId, ADMIN_ID, new BigDecimal("22.00")).execute(conn));
        conn.rollback();

        assertEquals(0, count("SELECT COUNT(*) FROM repair_order_extension WHERE repair_order_id = ?", repairId));
        assertEquals(2, count("SELECT COUNT(*) FROM facility_rental WHERE id IN (?, ?) AND status = 'CONFIRMED'",
                firstRental, secondRental));
        assertNoRentalMovements(firstRental);
        assertNoRentalMovements(secondRental);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void serviceRollsBackOrderAndRentalWhenRefundFails(boolean extension) throws Exception {
        int rentalId = createRental(rentalDate);
        int repairId;
        if (extension) {
            repairId = issueRepair(rentalDate.minusDays(2));
        } else {
            sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                            + "VALUES (1, ?, ?, ?, 'FACILITIES', 'ASSIGNED', 'Reparación', CURRENT_TIMESTAMP)",
                    FACILITY_ID, ADMIN_ID, ADMIN_ID);
            repairId = 0;
        }
        sql("ALTER TABLE facility_rental_refund ADD CONSTRAINT test_refund_failure CHECK (usage_amount = 0)");
        conn.commit();

        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            var service = Factories.service.forIncident();
            if (extension) {
                assertThrows(BusinessException.class,
                        () -> service.extendRepairOrder(repairId, ADMIN_ID, new BigDecimal("10.00")));
            } else {
                assertThrows(BusinessException.class,
                        () -> service.issueRepairOrder(1, ADMIN_ID, rentalDate.atTime(10, 0), BigDecimal.ONE));
            }
        }

        assertEquals(extension ? 1 : 0, count("SELECT COUNT(*) FROM repair_order"));
        assertEquals(0, count("SELECT COUNT(*) FROM repair_order_extension"));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'CONFIRMED'", rentalId));
        assertNoRentalMovements(rentalId);
    }

    @Test
    void reservationsAreAllowedBetweenRepairsOfDifferentIncidents() throws Exception {
        int firstOrder = issueRepair(rentalDate);
        sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                        + "VALUES (2, ?, ?, ?, 'FACILITIES', 'ASSIGNED', 'Segunda reparación', CURRENT_TIMESTAMP)",
                FACILITY_ID, ADMIN_ID, ADMIN_ID);
        new IssueRepairOrder(2, ADMIN_ID, rentalDate.atTime(13, 0), BigDecimal.ONE).execute(conn);

        assertFalse(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(10, 0), 1).execute(conn));
        assertTrue(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(11, 0), 1).execute(conn));
        assertFalse(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(13, 0), 1).execute(conn));
        assertTrue(book(rentalDate.atTime(11, 0), 1) > 0);
        assertThrows(BusinessException.class, () -> book(rentalDate.atTime(13, 0), 2));

        new CloseRepairOrder(firstOrder, ADMIN_ID).execute(conn);
        assertTrue(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(10, 0), 1).execute(conn));
        assertFalse(new IsTimeSlotFree(FACILITY_ID, rentalDate.atTime(13, 0), 1).execute(conn));
    }

    @Test
    void inspectionKeepsOrReturnsTheAlreadyChargedDeposit() throws Exception {
        int goodRental = createRental(rentalDate);
        int badRental = createRental(rentalDate.plusWeeks(1));

        LocalDateTime yesterday = LocalDate.now().minusDays(1).atStartOfDay();
        sql("UPDATE facility_rental SET start_datetime = ?, end_datetime = ? WHERE id = ?",
                yesterday, yesterday.withHour(23).withMinute(59).withSecond(59), goodRental);
        LocalDateTime twoDaysAgo = LocalDate.now().minusDays(2).atStartOfDay();
        sql("UPDATE facility_rental SET start_datetime = ?, end_datetime = ? WHERE id = ?",
                twoDaysAgo, twoDaysAgo.withHour(23).withMinute(59).withSecond(59), badRental);

        assertEquals(2, new MarkPendingInspections().execute(conn));
        new InspectRental(goodRental, true, ADMIN_ID).execute(conn);
        new InspectRental(badRental, false, ADMIN_ID).execute(conn);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'COMPLETED' AND inspection_result = 'GOOD' "
                + "AND deposit_status = 'CHARGED'", goodRental));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'COMPLETED' AND inspection_result = 'BAD' "
                + "AND deposit_status = 'CHARGED'", badRental));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? "
                + "AND usage_amount = 0 AND deposit_amount = 300 AND approved_at IS NULL", goodRental));
        assertEquals(0, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ?", badRental));
        new ApproveRentalRefund(goodRental, ADMIN_ID).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id = m.foreseen_income_id "
                + "WHERE f.type = 'THIRD_PARTY_RENTAL' AND f.entity_id = ? AND m.made_income = -300", goodRental));
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME f WHERE f.type = 'THIRD_PARTY_RENTAL' "
                + "AND f.entity_id = ? AND (SELECT SUM(made_income) FROM MADE_INCOME WHERE foreseen_income_id = f.id) = 600", goodRental));
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME f WHERE f.type = 'THIRD_PARTY_RENTAL' "
                + "AND f.entity_id = ? AND (SELECT SUM(made_income) FROM MADE_INCOME WHERE foreseen_income_id = f.id) = 900", badRental));
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void inspectionPreservesLegacyRentalWithUnchargedDeposit(boolean goodCondition) throws Exception {
        int rentalId = createRental(rentalDate);
        LocalDateTime yesterday = LocalDate.now().minusDays(1).atStartOfDay();
        sql("UPDATE facility_rental SET deposit_status = 'PENDING', start_datetime = ?, end_datetime = ? WHERE id = ?",
                yesterday, yesterday.plusHours(23), rentalId);
        new InspectRental(rentalId, goodCondition, ADMIN_ID).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND status = 'COMPLETED' "
                + "AND deposit_status = ?", rentalId, goodCondition ? "NOT_CHARGED" : "CHARGED"));
        assertEquals(0, count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ?", rentalId));
    }

    @Test
    void refundSchemaCanBeAddedToExistingDatabaseWithoutLosingRentals() throws Exception {
        int rentalId = createRental(rentalDate);
        sql("DROP TABLE facility_rental_refund");
        script("create_rental_refund");
        script("create_rental_refund");
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? AND deposit_status = 'CHARGED'", rentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM facility_rental_refund"));
    }

    private int createRental(LocalDate date) {
        return new CreateRental(new RentalRequest(FACILITY_ID, date, customerId,
                null, null, null, null, ADMIN_ID)).execute(conn);
    }

    private int book(LocalDateTime start, Integer... members) {
        return new CreateReservation(FACILITY_ID, start, 1, List.of(members)).execute(conn);
    }

    private Course course(LocalDate date) {
        Course course = new Course();
        Facility facility = new Facility();
        facility.setId(FACILITY_ID);
        Employee trainer = new Employee();
        trainer.setId(TRAINER_ID);

        course.setName("Cursillo de prueba");
        course.setSport("Natación");
        course.setFacility(facility);
        course.setTrainer(trainer);
        course.setMaxPlaces(4);
        course.setStartDate(date);
        course.setEndDate(date);
        course.setDaysOfWeek(Set.of(DayOfWeek.MONDAY));
        course.setStartTime(java.time.LocalTime.of(10, 0));
        course.setEndTime(java.time.LocalTime.of(11, 0));
        return course;
    }

    private int issueRepair(LocalDate date) throws Exception {
        sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                        + "VALUES (1, ?, ?, ?, 'FACILITIES', 'ASSIGNED', 'Reparación de prueba', CURRENT_TIMESTAMP)",
                FACILITY_ID, ADMIN_ID, ADMIN_ID);
        return new IssueRepairOrder(1, ADMIN_ID, date.atTime(10, 0),
                new BigDecimal("1.00")).execute(conn);
    }

    private void script(String name) throws Exception {
        try (var reader = Files.newBufferedReader(
                Path.of("src/main/resources/sqlScripts/" + name + ".sql"))) {
            RunScript.execute(conn, reader);
        }
    }

    private void sql(String query, Object... args) throws Exception {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            statement.executeUpdate();
        }
    }

    private int count(String query, Object... args) throws Exception {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            try (var results = statement.executeQuery()) {
                assertTrue(results.next());
                return results.getInt(1);
            }
        }
    }

    private void assertRentalMovements(int rentalId, BigDecimal usage, BigDecimal deposit) throws Exception {
        if (count("SELECT COUNT(*) FROM facility_rental_refund WHERE rental_id = ? AND approved_at IS NULL", rentalId) == 1) {
            assertNoRefundMovements(rentalId);
            new ApproveRentalRefund(rentalId, ADMIN_ID).execute(conn);
        }
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME f JOIN facility_rental r ON r.id=f.entity_id "
                + "WHERE f.type = 'THIRD_PARTY_RENTAL' AND f.entity_id = ? "
                + "AND f.amount = r.usage_price-r.compensation_amount", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id = m.foreseen_income_id "
                + "WHERE f.type = 'THIRD_PARTY_RENTAL' AND f.entity_id = ? AND m.made_income = ? "
                + "AND m.description LIKE 'Devolución del alquiler%'", rentalId, usage.negate()));
        assertEquals(deposit.signum() == 0 ? 0 : 1,
                count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id = m.foreseen_income_id "
                        + "WHERE f.type = 'THIRD_PARTY_RENTAL' AND f.entity_id = ? AND m.description LIKE 'Devolución de la fianza%' "
                        + "AND m.made_income = ?", rentalId, deposit.negate()));
        assertEquals(deposit.signum() == 0 ? 3 : 5,
                count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id = m.foreseen_income_id "
                        + "WHERE f.type = 'THIRD_PARTY_RENTAL' AND f.entity_id = ?", rentalId));
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME f WHERE f.type = 'THIRD_PARTY_RENTAL' "
                + "AND f.entity_id = ? AND (SELECT SUM(m.made_income) FROM MADE_INCOME m WHERE m.foreseen_income_id = f.id) = 0", rentalId));
    }

    private void assertNoRefundMovements(int rentalId) throws Exception {
        assertEquals(0, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id=m.foreseen_income_id "
                + "WHERE f.type='THIRD_PARTY_RENTAL' AND f.entity_id=? AND m.made_income < 0", rentalId));
    }

    private void assertNoRentalMovements(int rentalId) throws Exception {
        assertEquals(1, count("SELECT COUNT(*) FROM FORESEEN_INCOME WHERE type='THIRD_PARTY_RENTAL' AND entity_id=?", rentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM MADE_INCOME m JOIN FORESEEN_INCOME f ON f.id=m.foreseen_income_id "
                + "WHERE f.type='THIRD_PARTY_RENTAL' AND f.entity_id=?", rentalId));
    }
}
