package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway.CancellationDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
import ips.clubmanagement.model.service.course.commands.GetAvailablePlaces;
import ips.clubmanagement.model.service.course.commands.AddMemberToCourse;
import ips.clubmanagement.model.service.incident.commands.IssueRepairOrder;
import ips.clubmanagement.model.service.incident.commands.ExtendRepairOrder;
import ips.clubmanagement.model.service.incident.commands.ResolveDueRepairOrders;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.ReservationService.CancellationResult;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationReason;
import ips.clubmanagement.model.service.voucher.commands.PurchaseVouchers;
import ips.clubmanagement.ui.member.reservation.MyReservationsPanel;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JTable;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static ips.clubmanagement.model.service.reservation.ReservationService.CancellationStatus.COMPLETED;
import static ips.clubmanagement.model.service.reservation.ReservationService.CancellationStatus.REQUESTED;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.*;

class TestHU36870CancelarReservas {

    private static final int POOL = 150;
    private static final int PADEL = 151;
    private final LocalDateTime start = LocalDate.now().plusWeeks(3)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).atTime(10, 0);
    private final String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL";
    private Connection conn;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(url);
        script("reset");
        conn.setAutoCommit(false);
        sql("INSERT INTO team(id, name) VALUES (1, 'Equipo')");
        sql("INSERT INTO facility(id, name, type, capacity, team_id) VALUES "
                + "(150, 'Piscina', 'POOL', 10, 1), (151, 'Pista', 'PADEL', 4, 1)");
        sql("INSERT INTO voucher_type(id, name, facility_type, price, included_uses) VALUES "
                + "(1, 'Piscina', 'POOL', 10, 10), (2, 'Pista', 'PADEL', 10, 10)");
        for (int member = 1; member <= 3; member++) {
            sql("INSERT INTO club_member(id, name, birth_date) VALUES (?, 'Socio', DATE '1990-01-01')", member);
            new PurchaseVouchers(member, Map.of(1, 1, 2, 1)).execute(conn);
        }
    }

    @AfterEach
    void tearDown() throws Exception {
        conn.close();
    }

    @Test
    void repairBlocksOnlyReservationsThatOverlapItsPeriod() throws Exception {
        repair(POOL, start, "2");
        assertFalse(new IsTimeSlotFree(POOL, start, 1).execute(conn));
        assertTrue(new IsTimeSlotFree(POOL, start.minusHours(1), 1).execute(conn));
        assertTrue(new IsTimeSlotFree(POOL, start.plusHours(2), 1).execute(conn));
        assertTrue(new IsTimeSlotFree(PADEL, start, 1).execute(conn));
        assertThrows(BusinessException.class, () -> book(POOL, start, 1));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use"));
        book(POOL, start.minusHours(1), 1);
        book(POOL, start.plusHours(2), 2);
        book(PADEL, start, 1, 2);
        assertEquals(3, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void extensionBlocksTheNewPartOfTheRepair() throws Exception {
        int orderId = repair(POOL, start, "1");
        new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn);
        assertThrows(BusinessException.class, () -> book(POOL, start.plusHours(1), 1));
        book(POOL, start.plusHours(2), 1);
    }

    @Test
    void extensionCancelsAffectedReservationsAndRecordsCompensation() throws Exception {
        int affected = book(PADEL, start, 1, 2);
        int unrelated = book(POOL, start, 3);
        int orderId = repair(PADEL, start.minusHours(1), "1");
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn);
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", unrelated));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id=? AND refunded_at IS NOT NULL", affected));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation WHERE repair_order_id=?", orderId));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_compensation vc JOIN reservation_cancellation rc "
                + "ON rc.id=vc.cancellation_id WHERE rc.repair_order_id=?", orderId));
    }

    @Test
    void extensionCancelsOnlyNewlyAffectedCourseSessions() throws Exception {
        new CreateCourse(course()).execute(conn);
        int orderId = repair(PADEL, start.minusHours(1), "1");
        assertEquals(0, count("SELECT COUNT(*) FROM course_session_exception"));
        new ExtendRepairOrder(orderId, 2, BigDecimal.ONE).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM course_session_exception WHERE session_date=? AND repair_order_id=?",
                start.toLocalDate(), orderId));
        assertEquals(0, count("SELECT COUNT(*) FROM course_session_exception WHERE session_date=?",
                start.plusWeeks(1).toLocalDate()));
    }

    @Test
    void extensionRollsBackWhenRefundFails() throws Exception {
        int affected = book(PADEL, start, 1, 2);
        int orderId = repair(PADEL, start.minusHours(1), "1");
        sql("DELETE FROM voucher_use WHERE reservation_id=? AND member_id=2", affected);
        conn.commit();
        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            assertThrows(BusinessException.class,
                    () -> Factories.service.forIncident().extendRepairOrder(orderId, 2, BigDecimal.ONE));
        }
        assertEquals(0, count("SELECT COUNT(*) FROM repair_order_extension WHERE repair_order_id=?", orderId));
        assertEquals(1, count("SELECT COUNT(*) FROM repair_order WHERE id=? AND estimated_end_at=?", orderId, start));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_cancellation WHERE repair_order_id=?", orderId));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id=? AND refunded_at IS NOT NULL", affected));
    }

    @Test
    void issuingRepairCancelsParticipantsAndLinksCompensationToOrder() throws Exception {
        int affected = book(PADEL, start, 1, 2);
        int unaffected = book(POOL, start, 3);
        request(affected, 1, start.minusDays(1));
        int orderId = repair(PADEL, start.plusMinutes(30), "1");
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", unaffected));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id=? AND refunded_at IS NOT NULL", affected));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation "
                + "WHERE reservation_id=? AND repair_order_id=? AND reason='MAINTENANCE' AND status='COMPLETED'",
                affected, orderId));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_compensation vc "
                + "JOIN reservation_cancellation rc ON rc.id=vc.cancellation_id WHERE rc.repair_order_id=?", orderId));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation "
                + "WHERE reservation_id=? AND reason='VOLUNTARY' AND status='EXPIRED'", affected));
    }

    @Test
    void issuingRepairCancelsOnlyTheAffectedCourseSession() throws Exception {
        new CreateCourse(course()).execute(conn);
        int orderId = repair(PADEL, start.plusMinutes(30), "1");
        assertEquals(1, count("SELECT COUNT(*) FROM course_session_exception WHERE session_date=? AND repair_order_id=?",
                start.toLocalDate(), orderId));
        assertEquals(0, count("SELECT COUNT(*) FROM course_session_exception WHERE session_date=?",
                start.plusWeeks(1).toLocalDate()));
        sql("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=?", orderId);
        assertTrue(new IsTimeSlotFree(PADEL, start, 1).execute(conn));
        assertFalse(new IsTimeSlotFree(PADEL, start.plusWeeks(1), 1).execute(conn));
    }

    @Test
    void cancelledSessionDoesNotOccupyFacilityOrTrainerForAnotherCourse() throws Exception {
        Course original = course();
        new CreateCourse(original).execute(conn);
        int orderId = repair(PADEL, start.plusMinutes(30), "1");
        sql("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=?", orderId);
        original.setName("Nuevo cursillo");
        original.setEndDate(start.toLocalDate());
        new CreateCourse(original).execute(conn);
        assertEquals(2, count("SELECT COUNT(*) FROM course"));
        assertEquals(1, count("SELECT COUNT(*) FROM course_session_exception"));
    }

    @Test
    void cancelledSessionDoesNotCauseAConflictWhenEnrollingInAnotherCourse() throws Exception {
        Course original = course();
        original.setEndDate(start.toLocalDate());
        new CreateCourse(original).execute(conn);
        int orderId = repair(PADEL, start.plusMinutes(30), "1");
        sql("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=?", orderId);
        Facility other = new Facility();
        other.setId(POOL);
        original.setFacility(other);
        original.setName("Otro cursillo");
        new CreateCourse(original).execute(conn);
        new AddMemberToCourse(1, 1).execute(conn);
        new AddMemberToCourse(2, 1).execute(conn);
        assertEquals(2, count("SELECT COUNT(*) FROM inscriptions WHERE member_id=1 AND active=TRUE"));
    }

    @Test
    void overlappingRepairsKeepTheOriginalSessionCancellation() throws Exception {
        new CreateCourse(course()).execute(conn);
        int firstOrder = repair(PADEL, start.plusMinutes(30), "1");
        sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                + "VALUES (2, ?, 2, 2, 'OTHER', 'ASSIGNED', 'Otra reparación', CURRENT_TIMESTAMP)", PADEL);
        new IssueRepairOrder(2, 2, start.plusMinutes(45), BigDecimal.ONE).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM course_session_exception WHERE session_date=?", start.toLocalDate()));
        assertEquals(1, count("SELECT COUNT(*) FROM course_session_exception WHERE repair_order_id=?", firstOrder));
    }

    @Test
    void issuingRepairCancelsAnOngoingReservation() throws Exception {
        int affected = book(POOL, start, 1);
        LocalDateTime now = LocalDateTime.now();
        sql("UPDATE reservation SET start_datetime=? WHERE id=?", now.minusMinutes(10), affected);
        int orderId = repair(POOL, now.plusMinutes(1), "1");
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation WHERE repair_order_id=?", orderId));
        assertEquals(1, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id=? AND refunded_at IS NOT NULL", affected));
    }

    @Test
    void issuingRepairRollsBackWhenARefundCannotBeCompleted() throws Exception {
        int affected = book(PADEL, start, 1, 2);
        sql("DELETE FROM voucher_use WHERE reservation_id=? AND member_id=2", affected);
        sql("INSERT INTO employee(id, name, role) VALUES (2, 'Empleado', 'EMPLOYEE')");
        sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                + "VALUES (1, ?, 2, 2, 'FACILITIES', 'ASSIGNED', 'Reparación', CURRENT_TIMESTAMP)", PADEL);
        conn.commit();
        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            assertThrows(BusinessException.class, () -> Factories.service.forIncident()
                    .issueRepairOrder(1, 2, start.plusMinutes(30), BigDecimal.ONE));
        }
        assertEquals(0, count("SELECT COUNT(*) FROM repair_order"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id=?", affected));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_cancellation WHERE reservation_id=?", affected));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_compensation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id=? AND refunded_at IS NOT NULL", affected));
    }

    @Test
    void closedRepairDoesNotBlockReservation() throws Exception {
        int orderId = repair(POOL, start, "2");
        assertFalse(new IsTimeSlotFree(POOL, start, 1).execute(conn));
        sql("UPDATE repair_order SET completed_at=CURRENT_TIMESTAMP WHERE id=?", orderId);
        assertTrue(new IsTimeSlotFree(POOL, start, 1).execute(conn));
        book(POOL, start, 1);
        assertEquals(1, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void overdueOrderKeepsFacilityUnavailableUntilItIsClosed() throws Exception {
        int orderId = repair(POOL, start, "1");
        LocalDateTime oldStart = LocalDateTime.now().minusWeeks(5);
        sql("UPDATE repair_order SET starts_at=?, estimated_end_at=? WHERE id=?",
                oldStart, oldStart.plusHours(1), orderId);
        assertFalse(new IsTimeSlotFree(POOL, start, 1).execute(conn));
        assertThrows(BusinessException.class, () -> book(POOL, start, 1));
        assertEquals(1, new ResolveDueRepairOrders().execute(conn));
        assertTrue(new IsTimeSlotFree(POOL, start, 1).execute(conn));
        book(POOL, start, 1);
    }

    @Test
    void openRepairWithUnknownEndBlocksReservationsAfterItStarts() throws Exception {
        int orderId = repair(POOL, start, "2");
        sql("UPDATE repair_order SET estimated_end_at=NULL WHERE id=?", orderId);
        assertThrows(BusinessException.class, () -> book(POOL, start.plusHours(3), 1));
        book(POOL, start.minusHours(1), 1);
    }

    @Test
    void repairPreventsCourseWithAnOverlappingSessionWithoutCancellingReservations() throws Exception {
        int reservationId = book(PADEL, start, 1, 2);
        Course course = course();
        repair(PADEL, start.plusWeeks(1).plusMinutes(30), "1");
        assertEquals(0, new GetAvailablePlaces(course).execute(conn));
        assertThrows(BusinessException.class, () -> new CreateCourse(course).execute(conn));
        assertEquals(0, count("SELECT COUNT(*) FROM course"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ?", reservationId));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_compensation"));
    }

    @Test
    void courseCanUseFacilityWhenNoSessionOverlapsRepair() throws Exception {
        Course course = course();
        repair(PADEL, start.plusDays(1), "1");
        assertEquals(4, new GetAvailablePlaces(course).execute(conn));
        new CreateCourse(course).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM course"));
    }

    @Test
    void courseCanEndWhenRepairBegins() throws Exception {
        Course course = course();
        repair(PADEL, start.plusHours(1), "1");
        new CreateCourse(course).execute(conn);
        assertEquals(1, count("SELECT COUNT(*) FROM course"));
    }

    private int repair(int facilityId, LocalDateTime repairStart, String hours) throws Exception {
        sql("INSERT INTO employee(id, name, role) VALUES (2, 'Empleado', 'EMPLOYEE')");
        sql("INSERT INTO incident(id, facility_id, creator_id, assignee_id, type, status, description, created_at) "
                + "VALUES (1, ?, 2, 2, 'FACILITIES', 'ASSIGNED', 'Reparación', CURRENT_TIMESTAMP)", facilityId);
        return new IssueRepairOrder(1, 2, repairStart, new BigDecimal(hours)).execute(conn);
    }

    @ParameterizedTest
    @CsvSource({"3600,0", "43199,0", "43200,0", "43201,1"})
    void individualCancellationUsesOriginalDeadline(int secondsBefore, int expectedRefund) throws Exception {
        int id = book(POOL, start, 1);
        assertEquals(new CancellationResult(COMPLETED, 1, expectedRefund),
                request(id, 1, start.minusSeconds(secondsBefore)));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(expectedRefund, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertThrows(BusinessException.class, () -> request(id, 1, start.minusHours(1)));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation"));
    }

    @Test
    void rejectsLessThanOneHour() throws Exception {
        int id = book(POOL, start, 1);
        assertThrows(BusinessException.class, () -> request(id, 1, start.minusMinutes(59)));
        assertThrows(BusinessException.class, () -> request(id, 1, start.minusHours(1).plusNanos(1)));
        assertThrows(BusinessException.class, () -> request(id, 1, start.plusSeconds(1)));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_cancellation"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_member"));
    }

    @Test
    void organizerCanLeaveWhileGroupStillMeetsMinimum() throws Exception {
        int id = book(PADEL, start, 1, 2, 3);
        assertEquals(new CancellationResult(COMPLETED, 1, 1), request(id, 1, start.minusDays(1)));
        var summary = new FindMemberReservationSummaries(2).execute(conn).get(0);
        assertEquals(1, summary.organizerMemberId());
        assertEquals(2, summary.participants().size());
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NULL"));
    }

    @Test
    void groupRequiresEveryRequestAndRefundsAccordingToEachRequest() throws Exception {
        int id = book(PADEL, start, 1, 2);
        assertEquals(new CancellationResult(REQUESTED, 0, 0), request(id, 1, start.minusHours(12).minusNanos(1)));
        assertTrue(new FindMemberCancellationOverview(1).execute(conn).isPending(id));
        assertTrue(new FindMemberCancellationOverview(2).execute(conn).hasGroupRequest(id));
        assertFalse(new FindMemberCancellationOverview(3).execute(conn).hasGroupRequest(id));
        assertThrows(BusinessException.class, () -> request(id, 1, start.minusHours(12)));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(new CancellationResult(COMPLETED, 2, 1), request(id, 2, start.minusHours(2)));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status = 'COMPLETED'"));
        assertEquals(1, count("SELECT member_id FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member"));
        assertFalse(new FindMemberCancellationOverview(1).execute(conn).isPending(id));
    }

    @Test
    void memberPanelAcceptsGroupRequestAndRefreshesParticipants() throws Exception {
        int id = book(PADEL, start, 1, 2);
        request(id, 1, LocalDateTime.now());
        conn.commit();
        SwingUtilities.invokeAndWait(() -> {
            try (var databases = mockConstruction(AppDatabase.class, (db, context) -> {
                Connection transaction = DriverManager.getConnection(url);
                transaction.setAutoCommit(false);
                when(db.getConnection()).thenReturn(transaction);
            }); var dialogs = mockStatic(JOptionPane.class)) {
                dialogs.when(() -> JOptionPane.showConfirmDialog(any(), any(), anyString(), anyInt()))
                        .thenReturn(JOptionPane.YES_OPTION);
                var screen = new MyReservationsPanel(null);
                var panel = screen.getCenterPanel();
                Member member = new Member();
                member.setId(1);
                screen.onShow(member);
                JTable table = findComponent(panel, JTable.class, null).orElseThrow();
                table.setRowSelectionInterval(0, 0);
                assertFalse(findComponent(panel, JButton.class, "Solicitud pendiente").orElseThrow().isEnabled());
                member.setId(2);
                screen.onShow(member);
                table.setRowSelectionInterval(0, 0);
                JButton accept = findComponent(panel, JButton.class, "Aceptar cancelación grupal").orElseThrow();
                assertTrue(accept.isEnabled());
                accept.doClick();
                assertEquals(0, table.getRowCount());
                assertFalse(accept.isEnabled());
                screen.onLeave();
            }
        });
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status = 'COMPLETED'"));
    }

    @Test
    void blockedMemberSeesEndOfBlockAndCannotAcceptFromPanel() throws Exception {
        for (int day = 0; day < 3; day++) {
            request(book(POOL, start.plusDays(day), 1), 1, LocalDateTime.now().minusDays(2 - day));
        }
        int group = book(PADEL, start.plusDays(3), 1, 2);
        request(group, 2, LocalDateTime.now());
        conn.commit();
        SwingUtilities.invokeAndWait(() -> {
            try (var databases = mockConstruction(AppDatabase.class, (db, context) -> {
                Connection transaction = DriverManager.getConnection(url);
                transaction.setAutoCommit(false);
                when(db.getConnection()).thenReturn(transaction);
            })) {
                var screen = new MyReservationsPanel(null);
                Member member = new Member();
                member.setId(1);
                screen.onShow(member);
                var panel = screen.getCenterPanel();
                var table = findComponent(panel, JTable.class, null).orElseThrow();
                assertEquals(1, table.getRowCount());
                table.setRowSelectionInterval(0, 0);
                assertFalse(findComponent(panel, JButton.class, "Aceptar cancelación grupal")
                        .orElseThrow().isEnabled());
                String until = new FindMemberCancellationOverview(1).execute(conn).blockedUntil()
                        .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
                assertTrue(findComponent(panel, JLabel.class, "Cancelaciones bloqueadas hasta " + until
                        + ". Puedes seguir reservando y comprando bonos.").isPresent());
                screen.onLeave();
            }
        });
    }

    private static <T extends Component> Optional<T> findComponent(Container parent, Class<T> type, String label) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child)) {
                if (label == null || child instanceof JButton button && label.equals(button.getText())
                        || child instanceof JLabel text && label.equals(text.getText())) {
                    return Optional.of(type.cast(child));
                }
            }
            if (child instanceof Container container) {
                var match = findComponent(container, type, label);
                if (match.isPresent()) return match;
            }
        }
        return Optional.empty();
    }

    @Test
    void groupPlaysNormallyWhenActivityStartsWithoutUnanimity() throws Exception {
        int id = book(PADEL, start, 1, 2);
        LocalDateTime askedAt = LocalDateTime.now().minusHours(15).withNano(0);
        request(id, 1, askedAt);
        sql("UPDATE reservation SET start_datetime = LOCALTIMESTAMP WHERE id = ?", id);
        assertThrows(BusinessException.class, () -> new CancelReservation(id, 2).execute(conn));
        assertTrue(new ReservationsForMember(1).execute(conn).isEmpty());
        assertEquals(1, new ResolvePendingCancellations().execute(conn));
        assertEquals(0, new ResolvePendingCancellations().execute(conn));
        assertFalse(new FindMemberCancellationOverview(1).execute(conn).isPending(id));
        assertFalse(new FindMemberCancellationOverview(2).execute(conn).hasGroupRequest(id));
        assertTrue(new FindMemberReservationSummaries(1).execute(conn).isEmpty());
        var remaining = new FindMemberReservationSummaries(2).execute(conn).get(0);
        assertEquals(1, remaining.organizerMemberId());
        assertEquals(List.of("Socio (#2)"), remaining.participants());
        assertEquals(2, count("SELECT member_id FROM reservation_member"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NULL"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation WHERE member_id = 1 "
                + "AND status = 'EXPIRED' AND requested_at = ? AND resolved_at IS NOT NULL", askedAt));
        request(book(POOL, start.plusDays(1), 1), 1, askedAt.plusHours(1));
        request(book(POOL, start.plusDays(2), 1), 1, askedAt.plusHours(2));
        assertEquals(askedAt.plusHours(2).plusDays(7), new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
    }

    @Test
    void pendingAndCompletedRequestsBlockOnlyCancellationsForOneWeek() throws Exception {
        LocalDateTime third = start.minusDays(15);
        int first = book(PADEL, start, 1, 2);
        request(first, 1, third.minusDays(7));
        request(first, 2, third.minusDays(6));
        int second = book(POOL, start.plusDays(1), 1);
        request(second, 1, third.minusDays(4));
        assertNull(new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
        int pending = book(PADEL, start.plusDays(2), 1, 2);
        request(pending, 1, third);
        var overview = new FindMemberCancellationOverview(1).execute(conn);
        assertEquals(third.plusDays(7), overview.blockedUntil());
        assertTrue(overview.isBlocked(third));
        assertEquals(new CancellationResult(COMPLETED, 2, 2), request(pending, 2, third.plusHours(1)));
        assertEquals(overview.blockedUntil(), new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
        assertEquals(3, count("SELECT COUNT(*) FROM reservation_cancellation WHERE member_id = 1"));
        new PurchaseVouchers(1, Map.of(1, 1)).execute(conn);
        int next = book(POOL, start.plusDays(3), 1);
        assertThrows(BusinessException.class, () -> request(next, 1, third.plusDays(7).minusSeconds(1)));
        assertFalse(overview.isBlocked(third.plusDays(7)));
        assertEquals(COMPLETED, request(next, 1, third.plusDays(7)).status());
    }

    @Test
    void simultaneousRequestsFromOneMemberRecordOnlyOneVote() throws Exception {
        int id = book(PADEL, start, 1, 2);
        var attempt = attemptCancellation(id, "Ya has solicitado");
        assertEquals(Set.of(true, false), Set.copyOf(executeTogether(attempt, attempt)));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
    }

    @Test
    void concurrentRequestsForDifferentFacilitiesCannotExceedThree() throws Exception {
        request(book(POOL, start, 1), 1, LocalDateTime.now().minusDays(2));
        request(book(POOL, start.plusDays(1), 1), 1, LocalDateTime.now().minusDays(1));
        int individual = book(POOL, start.plusDays(2), 1);
        int group = book(PADEL, start.plusDays(3), 1, 2);
        String blocked = "No puedes cancelar reservas hasta";
        var results = executeTogether(attemptCancellation(individual, blocked), attemptCancellation(group, blocked));
        assertEquals(Set.of(true, false), Set.copyOf(results));
        assertEquals(3, count("SELECT COUNT(*) FROM reservation_cancellation WHERE member_id = 1"));
        assertTrue(new FindMemberCancellationOverview(1).execute(conn).isBlocked(LocalDateTime.now()));
    }

    private Command<Boolean> attemptCancellation(int id, String expectedRejection) {
        return tx -> {
            try {
                new CancelReservation(id, 1).execute(tx);
                return true;
            } catch (BusinessException rejected) {
                assertTrue(rejected.getMessage().contains(expectedRejection));
                return false;
            }
        };
    }

    @Test
    void thirdCompletedCancellationWithinSevenDaysStartsBlock() {
        LocalDateTime third = start.minusDays(10);
        request(book(POOL, start, 1), 1, third.minusDays(6));
        request(book(POOL, start.plusDays(1), 1), 1, third.minusDays(2));
        request(book(POOL, start.plusDays(2), 1), 1, third);
        assertEquals(third.plusDays(7), new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
    }

    @Test
    void threeCompletedRequestsOutsideSevenDaysDoNotBlock() throws Exception {
        LocalDateTime third = start.minusDays(10);
        request(book(POOL, start, 1), 1, third.minusDays(7).minusNanos(1));
        request(book(POOL, start.plusDays(1), 1), 1, third.minusDays(1));
        request(book(POOL, start.plusDays(2), 1), 1, third);
        assertNull(new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
    }

    @Test
    void historicalRowsForSameParticipationCountAtFirstRequestOnly() {
        LocalDateTime first = start.minusDays(20);
        var requested = new CancellationDto(1, 1, 1, "VOLUNTARY", "REQUESTED", first, null);
        var completed = new CancellationDto(2, 1, 1, "VOLUNTARY", "COMPLETED",
                first.plusDays(1), first.plusDays(2));
        var second = new CancellationDto(3, 2, 1, "VOLUNTARY", "EXPIRED", first.plusDays(2), first.plusDays(3));
        var outside = new CancellationDto(4, 3, 1, "VOLUNTARY", "COMPLETED",
                first.plusDays(7).plusSeconds(1), first.plusDays(8));
        assertNull(CancellationBlockPolicy.blockedUntil(List.of(completed, requested, second, outside)));
    }

    @ParameterizedTest
    @EnumSource(ForcedCancellationReason.class)
    void forcedCancellationRefundsAndAwardsOneExtraUseOnlyOnce(ForcedCancellationReason reason) throws Exception {
        int id = book(PADEL, start, 1, 2);
        request(id, 1, LocalDateTime.now());
        var force = new ForceCancelReservations(PADEL, start.minusMinutes(5), start.plusMinutes(10), reason);
        var result = force.execute(conn);
        assertEquals(2, result.cancelledParticipants());
        assertEquals(2, result.refundedUses());
        assertEquals(2, result.compensationUses());
        assertEquals(0, force.execute(conn).compensationUses());
        assertEquals(0, new ForceCancelReservations(id, reason).execute(conn).refundedUses());
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status = 'EXPIRED'"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation WHERE reason = ?", reason.name()));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_compensation"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation c "
                + "JOIN voucher_use u ON u.reservation_id = c.reservation_id AND u.member_id = c.member_id "
                + "JOIN voucher_compensation b ON b.cancellation_id = c.id AND b.voucher_id = u.voucher_id "
                + "WHERE c.reservation_id = ? AND c.reason = ? AND c.status = 'COMPLETED' "
                + "AND c.resolved_at IS NOT NULL AND u.refunded_at IS NOT NULL AND b.created_at IS NOT NULL",
                id, reason.name()));
        assertEquals(3, count("SELECT COUNT(*) FROM voucher_purchase"));
        assertEquals(6, count("SELECT COUNT(*) FROM voucher"));
        var balances = Factories.persistence.createVoucherGateway().findBalancesByMemberId(1, conn);
        assertEquals(11, balances.stream().filter(b -> b.facilityType().equals("PADEL"))
                .findFirst().orElseThrow().remainingUses());
        for (int day = 1; day <= 2; day++) {
            int other = book(POOL, start.plusDays(day), 1);
            new ForceCancelReservations(other, reason).execute(conn);
        }
        assertNull(new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
        for (int day = 3; day <= 4; day++) {
            int other = book(POOL, start.plusDays(day), 1);
            request(other, 1, LocalDateTime.now());
        }
        assertTrue(new FindMemberCancellationOverview(1).execute(conn).isBlocked(LocalDateTime.now()));
    }

    @Test
    void compensationCanActuallyBeSpentAfterOriginalBalanceRunsOut() throws Exception {
        sql("UPDATE voucher_type SET included_uses = 1 WHERE id = 1");
        int first = book(POOL, start, 1);
        assertFalse(new CheckReservationVouchers(POOL, List.of(1)).execute(conn));
        new ForceCancelReservations(first, ForcedCancellationReason.MAINTENANCE).execute(conn);
        book(POOL, start.plusDays(1), 1);
        assertTrue(new CheckReservationVouchers(POOL, List.of(1)).execute(conn));
        book(POOL, start.plusDays(2), 1);
        assertFalse(new CheckReservationVouchers(POOL, List.of(1)).execute(conn));
        assertThrows(BusinessException.class, () -> book(POOL, start.plusDays(3), 1));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NULL"));
        assertEquals(1, count("SELECT COUNT(DISTINCT voucher_id) FROM voucher_use"));
    }

    @Test
    void simultaneousForcedCancellationsRecordOneRefundAndBonusPerMember() throws Exception {
        int id = book(PADEL, start, 1, 2);
        var byId = new ForceCancelReservations(id, ForcedCancellationReason.MAINTENANCE);
        var byFacility = new ForceCancelReservations(PADEL, start, start.plusHours(1),
                ForcedCancellationReason.THIRD_PARTY);
        var results = executeTogether(byId, byFacility);
        assertEquals(Set.of(0, 2), Set.of(results.get(0).compensationUses(), results.get(1).compensationUses()));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_compensation"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation"));
    }

    @Test
    void overlappingExpiryWorkersOnlyResolveTheRequesterOnce() throws Exception {
        int id = book(PADEL, start, 1, 2);
        request(id, 1, LocalDateTime.now().minusDays(1));
        sql("UPDATE reservation SET start_datetime = LOCALTIMESTAMP WHERE id = ?", id);
        var results = executeTogether(new ResolvePendingCancellations(), new ResolvePendingCancellations());
        assertEquals(Set.of(0, 1), Set.copyOf(results));
        assertEquals(2, count("SELECT member_id FROM reservation_member"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NULL"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status = 'EXPIRED'"));
    }

    private <T> List<T> executeTogether(Command<T> first, Command<T> second) throws Exception {
        conn.commit();
        var ready = new CountDownLatch(2);
        var workers = Executors.newFixedThreadPool(2);
        try {
            var one = workers.submit(() -> executeTransaction(first, ready));
            var two = workers.submit(() -> executeTransaction(second, ready));
            return List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
        } finally {
            workers.shutdownNow();
        }
    }

    private <T> T executeTransaction(Command<T> command, CountDownLatch ready) throws Exception {
        try (var tx = DriverManager.getConnection(url)) {
            tx.setAutoCommit(false);
            ready.countDown();
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            try {
                T result = command.execute(tx);
                tx.commit();
                return result;
            } catch (RuntimeException ex) {
                tx.rollback();
                throw ex;
            }
        }
    }

    @Test
    void courseAutomaticallyCancelsOnlyOverlappingSessions() throws Exception {
        book(PADEL, start, 1, 2);
        book(PADEL, start.plusWeeks(1), 1, 2);
        book(PADEL, start.plusDays(1), 1, 2);
        book(PADEL, start.plusHours(1), 1, 2);
        new CreateCourse(course()).execute(conn);
        assertEquals(4, count("SELECT COUNT(*) FROM voucher_compensation"));
        assertEquals(4, count("SELECT COUNT(*) FROM reservation_member"));
        assertThrows(BusinessException.class, () -> book(PADEL, start, 1, 2));
        assertTrue(new IsTimeSlotFree(PADEL, start.plusDays(2), 1).execute(conn));
    }

    @Test
    void failureOnSecondParticipantRollsBackCourseAndFirstRefundThroughService() throws Exception {
        int id = book(PADEL, start, 1, 2);
        request(id, 1, start.minusDays(1));
        Course course = course();
        sql("DELETE FROM voucher_use WHERE member_id = 2");
        conn.commit();
        try (var mocked = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            assertThrows(BusinessException.class, () -> Factories.service.createCourseService().createCourse(course));
            assertEquals(1, mocked.constructed().size());
        }
        assertEquals(0, count("SELECT COUNT(*) FROM course"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_compensation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status <> 'REQUESTED'"));
        assertTrue(new FindMemberCancellationOverview(1).execute(conn).isPending(id));
    }

    @Test
    void failedFinalVoteRollsBackEarlierRefundAndPreservesOriginalRequest() throws Exception {
        int id = book(PADEL, start, 1, 2);
        request(id, 1, LocalDateTime.now());
        sql("DELETE FROM voucher_use WHERE reservation_id = ? AND member_id = 2", id);
        conn.commit();
        try (var databases = mockConstruction(AppDatabase.class, (database, context) -> {
            Connection transaction = DriverManager.getConnection(url);
            transaction.setAutoCommit(false);
            when(database.getConnection()).thenReturn(transaction);
        })) {
            assertThrows(BusinessException.class,
                    () -> Factories.service.createReservationService().requestCancellation(id, 2));
            assertEquals(1, databases.constructed().size());
        }
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NOT NULL"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation"));
        assertEquals(1, count("SELECT member_id FROM reservation_cancellation WHERE status = 'REQUESTED'"));
    }

    @Test
    void demoContainsFutureReservationWithLinkedVoucherUse() throws Exception {
        script("reset");
        script("populate");
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_member rm "
                + "JOIN reservation r ON r.id = rm.reservation_id "
                + "JOIN club_member m ON m.id = r.organizer_member_id "
                + "JOIN voucher_use u ON u.member_id = rm.member_id AND u.reservation_id = r.id "
                + "JOIN voucher v ON v.id = u.voucher_id JOIN voucher_purchase vp ON vp.id = v.purchase_id "
                + "WHERE r.start_datetime > CURRENT_TIMESTAMP AND m.nif = '87654321X' AND vp.member_id = m.id"));
        int member = count("SELECT id FROM club_member WHERE nif = '87654321X'");
        int reservation = count("SELECT id FROM reservation WHERE organizer_member_id = ? "
                + "AND start_datetime > CURRENT_TIMESTAMP", member);
        assertEquals(COMPLETED, new CancelReservation(reservation, member).execute(conn).status());
    }

    @Test
    void participantCanAcceptPendingGroupCancellation() throws Exception {
        int reservation = book(PADEL, start, 1, 2);
        assertEquals(REQUESTED, new CancelReservation(reservation, 1).execute(conn).status());
        int member = 2;
        var overview = new FindMemberCancellationOverview(member).execute(conn);
        assertEquals(1, overview.groupPendingReservationIds().size());
        assertTrue(overview.groupPendingReservationIds().contains(reservation));
        assertEquals(2, new CancelReservation(reservation, member).execute(conn).cancelledParticipants());
    }

    @Test
    void footballCancellationsRespectMinimumAndResolvePendingRequests() throws Exception {
        int facility = 152;
        sql("INSERT INTO facility(id, name, type, capacity, team_id) VALUES (?, 'Campo', 'FOOTBALL', 32, 1)", facility);
        sql("INSERT INTO voucher_type(id, name, facility_type, price, included_uses) VALUES (3, 'Fútbol', 'FOOTBALL', 10, 10)");
        for (int member = 1; member <= 15; member++) {
            if (member > 3) {
                sql("INSERT INTO club_member(id, name, birth_date) VALUES (?, 'Socio', DATE '1990-01-01')", member);
            }
            new PurchaseVouchers(member, Map.of(3, 1)).execute(conn);
        }
        List<Integer> participants = java.util.stream.IntStream.rangeClosed(1, 15).boxed().toList();
        int football = new CreateReservation(facility, start, 1, participants).execute(conn);
        int organizer = count("SELECT organizer_member_id FROM reservation WHERE id = ?", football);
        assertEquals(COMPLETED, new CancelReservation(football, organizer).execute(conn).status());
        assertEquals(14, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ?", football));
        for (int voter : List.of(2, 3)) {
            assertEquals(REQUESTED, new CancelReservation(football, voter).execute(conn).status());
        }
        sql("UPDATE reservation SET start_datetime = LOCALTIMESTAMP WHERE id = ?", football);
        assertEquals(2, new ResolvePendingCancellations().execute(conn));
        assertEquals(12, count("SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ?", football));
        assertEquals(14, count("SELECT COUNT(*) FROM voucher_use WHERE reservation_id = ? AND refunded_at IS NULL", football));
        assertEquals(organizer, count("SELECT organizer_member_id FROM reservation WHERE id = ?", football));
    }

    private Course course() throws Exception {
        sql("INSERT INTO employee(id, name, role, team_id) VALUES (1, 'Entrenador', 'TRAINER', 1)");
        sql("INSERT INTO schedule(employee_id, start_date, end_date, shift_type, monday_start) "
                + "VALUES (1, ?, ?, 'FULL_TIME', TIME '08:00:00')", start.toLocalDate(), start.plusWeeks(1).toLocalDate());
        Course course = new Course();
        Facility facility = new Facility();
        facility.setId(PADEL);
        Employee trainer = new Employee();
        trainer.setId(1);
        course.setName("Cursillo de prueba");
        course.setSport("Pádel");
        course.setFacility(facility);
        course.setTrainer(trainer);
        course.setMaxPlaces(4);
        course.setStartDate(start.toLocalDate());
        course.setEndDate(start.plusWeeks(1).toLocalDate());
        course.setDaysOfWeek(Set.of(DayOfWeek.MONDAY));
        course.setStartTime(start.toLocalTime());
        course.setEndTime(start.plusHours(1).toLocalTime());
        return course;
    }

    private CancellationResult request(int id, int member, LocalDateTime time) {
        Clock clock = Clock.fixed(time.toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        return new CancelReservation(id, member, clock).execute(conn);
    }

    private int book(int facility, LocalDateTime date, Integer... members) {
        return new CreateReservation(facility, date, 1, List.of(members)).execute(conn);
    }

    private void script(String name) throws Exception {
        try (var reader = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/" + name + ".sql"))) {
            RunScript.execute(conn, reader);
        }
    }

    private void sql(String query, Object... args) throws Exception {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            statement.executeUpdate();
        }
    }

    private int count(String query, Object... args) throws Exception {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) statement.setObject(i + 1, args[i]);
            try (var results = statement.executeQuery()) {
                assertTrue(results.next());
                return results.getInt(1);
            }
        }
    }
}
