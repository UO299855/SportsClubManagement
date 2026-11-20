package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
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
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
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
import java.util.concurrent.Callable;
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
        assertEquals(new CancellationResult(REQUESTED, 0, 0), request(id, 1, start.minusHours(13)));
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
            }
        });
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_cancellation WHERE status = 'COMPLETED'"));
    }

    private static <T extends Component> Optional<T> findComponent(Container parent, Class<T> type, String label) {
        for (Component child : parent.getComponents()) {
            if (type.isInstance(child) && (label == null || child instanceof JButton button
                    && label.equals(button.getText()))) return Optional.of(type.cast(child));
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
        request(id, 1, LocalDateTime.now().minusHours(2));
        sql("UPDATE reservation SET start_datetime = ? WHERE id = ?", LocalDateTime.now().minusMinutes(1), id);
        assertThrows(BusinessException.class, () -> new CancelReservation(id, 2).execute(conn));
        assertFalse(new FindMemberCancellationOverview(1).execute(conn).isPending(id));
        assertFalse(new FindMemberCancellationOverview(2).execute(conn).hasGroupRequest(id));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE refunded_at IS NULL"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation"));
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
        new PurchaseVouchers(1, Map.of(1, 1)).execute(conn);
        int next = book(POOL, start.plusDays(3), 1);
        assertThrows(BusinessException.class, () -> request(next, 1, third.plusDays(7).minusSeconds(1)));
        assertFalse(overview.isBlocked(third.plusDays(7)));
        assertEquals(COMPLETED, request(next, 1, third.plusDays(7)).status());
    }

    @Test
    void simultaneousRequestsFromOneMemberRecordOnlyOneVote() throws Exception {
        int id = book(PADEL, start, 1, 2);
        conn.commit();
        var ready = new CountDownLatch(2);
        var pool = Executors.newFixedThreadPool(2);
        Callable<Boolean> attempt = () -> {
            try (Connection other = DriverManager.getConnection(url)) {
                other.setAutoCommit(false);
                ready.countDown();
                assertTrue(ready.await(10, TimeUnit.SECONDS));
                try {
                    new CancelReservation(id, 1).execute(other);
                    other.commit();
                    return true;
                } catch (BusinessException rejected) {
                    other.rollback();
                    assertTrue(rejected.getMessage().contains("Ya has solicitado"));
                    return false;
                }
            }
        };
        try {
            var first = pool.submit(attempt);
            var second = pool.submit(attempt);
            assertNotEquals(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_cancellation"));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation_member"));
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
        request(book(POOL, start, 1), 1, third.minusDays(7).minusSeconds(1));
        request(book(POOL, start.plusDays(1), 1), 1, third.minusDays(1));
        request(book(POOL, start.plusDays(2), 1), 1, third);
        assertNull(new FindMemberCancellationOverview(1).execute(conn).blockedUntil());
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
    void demoContainsFutureReservationsWithLinkedUsesAndAnAcceptableGroupRequest() throws Exception {
        script("reset");
        script("populate");
        assertEquals(24, count("SELECT COUNT(*) FROM reservation_member rm "
                + "JOIN reservation r ON r.id = rm.reservation_id "
                + "JOIN club_member m ON m.id = r.organizer_member_id "
                + "JOIN voucher_use u ON u.member_id = rm.member_id AND u.reservation_id = r.id "
                + "WHERE r.start_datetime > CURRENT_TIMESTAMP AND (m.nif LIKE 'HU36870-%' OR m.nif = 'RESERVA0001')"));
        int member = count("SELECT id FROM club_member WHERE nif = 'HU36870-G2B'");
        var overview = new FindMemberCancellationOverview(member).execute(conn);
        assertEquals(1, overview.groupPendingReservationIds().size());
        int id = overview.groupPendingReservationIds().iterator().next();
        assertEquals(2, new CancelReservation(id, member).execute(conn).cancelledParticipants());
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
