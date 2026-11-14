package ips.clubmanagement.reservation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.reservation.impl.commands.CheckReservationCooldown;
import ips.clubmanagement.model.service.reservation.impl.commands.CreateReservation;
import ips.clubmanagement.model.service.reservation.impl.commands.IsTimeSlotFree;

/**
 * HU 35925 - Reservar una instalacion.
 * Each test uses an isolated H2 database with real commands and gateways.
 * These are integration tests, not Swing interaction tests.
 */
class TestHU35925ReservarInstalacion {

    private static final int POOL_INDOOR = 1;
    private static final int POOL_OUTDOOR = 2;
    private static final int GYM = 3;
    private static final int PADEL = 4;
    private static final int FOOTBALL = 5;
    private static final int PADEL_SECOND = 6;
    private static final int TENNIS = 7;

    private static final int POOL_VOUCHER = 1;
    private static final int GYM_VOUCHER = 2;
    private static final int PADEL_VOUCHER = 3;
    private static final int FOOTBALL_VOUCHER = 4;

    private Connection conn;
    private LocalDate monday;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(
                "jdbc:h2:mem:hu35925_" + UUID.randomUUID() + ";MODE=MySQL");

        try (var reader = Files.newBufferedReader(
                Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reader);
        }

        sql("INSERT INTO team(id, name) VALUES (1, 'Equipo de prueba')");
        addFacility(POOL_INDOOR, "Piscina interior", "POOL", 2);
        addFacility(POOL_OUTDOOR, "Piscina exterior", "POOL", 2);
        addFacility(GYM, "Gimnasio", "GYM", 2);
        addFacility(PADEL, "Padel", "PADEL", 4);
        addFacility(FOOTBALL, "Futbol 7", "FOOTBALL", 32);
        addFacility(PADEL_SECOND, "Padel 2", "PADEL", 4);
        addFacility(TENNIS, "Tenis", "TENNIS_COURT", 4);

        // Forty members allow checking the maximum football group size.
        for (int id = 1; id <= 40; id++) {
            sql("INSERT INTO club_member(id, name) VALUES (?, ?)",
                    id, "Socio " + id);
        }

        addVoucherType(POOL_VOUCHER, "POOL");
        addVoucherType(GYM_VOUCHER, "GYM");
        addVoucherType(PADEL_VOUCHER, "PADEL");
        addVoucherType(FOOTBALL_VOUCHER, "FOOTBALL");

        // Use future weekdays, independent of when the suite is executed.
        monday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        conn.setAutoCommit(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) {
            conn.rollback();
            conn.close();
        }
    }

    // ---------- Individual bookings ----------

    @Test
    void individualReservationCreatesOneMemberAndConsumesOneUse() throws Exception {
        int voucher = grantVoucher(1, POOL_VOUCHER);

        int reservationId = create(POOL_INDOOR, at(0, 9), 2, 1);

        assertTrue(reservationId > 0);
        assertEquals(1, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(1, count("SELECT COUNT(*) FROM voucher_use WHERE voucher_id = ?", voucher));
        assertEquals(2, count("SELECT duration_hours FROM reservation WHERE id = ?", reservationId));
    }

    @Test
    void twoOneHourBookingsForSameTypeAreAllowed() throws Exception {
        grantVoucher(1, POOL_VOUCHER);

        create(POOL_INDOOR, at(0, 9), 1, 1);
        create(POOL_INDOOR, at(0, 13), 1, 1);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void twoOneHourBookingsInDifferentPoolsShareTheTypeLimit() throws Exception {
        grantVoucher(1, POOL_VOUCHER);

        create(POOL_INDOOR, at(0, 9), 1, 1);
        create(POOL_OUTDOOR, at(0, 13), 1, 1);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void thirdHourOfSameTypeWithinTwentyFourHoursIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, POOL_VOUCHER);
        create(POOL_INDOOR, at(0, 9), 1, 1);
        create(POOL_OUTDOOR, at(0, 13), 1, 1);

        assertFalse(new CheckReservationCooldown(
                POOL_INDOOR, at(0, 17), 1, List.of(1)).execute(conn));
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 17), 1, 1));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void oneMoreHourAfterTwoHourBookingIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, POOL_VOUCHER);
        create(POOL_INDOOR, at(0, 9), 2, 1);

        assertThrows(BusinessException.class,
                () -> create(POOL_OUTDOOR, at(0, 16), 1, 1));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void limitsAreIndependentForDifferentTypes() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, GYM_VOUCHER);

        create(POOL_INDOOR, at(0, 9), 2, 1);
        create(GYM, at(0, 12), 2, 1);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void exactlyTwentyFourHoursLaterTheQuotaResets() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, POOL_VOUCHER);

        create(POOL_INDOOR, at(0, 9), 2, 1);
        create(POOL_INDOOR, at(1, 9), 1, 1);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void rollingWindowAlsoAppliesAcrossMidnight() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, POOL_VOUCHER);
        create(POOL_INDOOR, at(0, 18), 2, 1);

        assertThrows(BusinessException.class,
                () -> create(POOL_OUTDOOR, at(1, 8), 1, 1));
    }

    @Test
    void overlappingReservationsForTheSameMemberAndTypeAreRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        grantVoucher(1, POOL_VOUCHER);
        create(POOL_INDOOR, at(0, 9), 1, 1);

        assertThrows(BusinessException.class,
                () -> create(POOL_OUTDOOR, at(0, 9), 1, 1));
    }

    // ---------- Availability and capacity ----------

    @Test
    void differentMembersCanShareIndividualFacilityUntilCapacity() throws Exception {
        for (int memberId = 1; memberId <= 3; memberId++) {
            grantVoucher(memberId, GYM_VOUCHER);
        }

        create(GYM, at(0, 9), 1, 1);
        create(GYM, at(0, 9), 1, 2);

        assertFalse(new IsTimeSlotFree(GYM, at(0, 9), 1).execute(conn));
        assertThrows(BusinessException.class,
                () -> create(GYM, at(0, 9), 1, 3));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void groupBookingsRequireExclusiveUseOfTheirFacility() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2, 3, 4);
        create(PADEL, at(0, 9), 2, 1, 2);

        assertFalse(new IsTimeSlotFree(PADEL, at(0, 10), 1).execute(conn));
        assertThrows(BusinessException.class,
                () -> create(PADEL, at(0, 10), 1, 3, 4));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void differentGroupFacilitiesCanBeBookedAtTheSameTime() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2, 3, 4);

        create(PADEL, at(0, 9), 1, 1, 2);
        create(PADEL_SECOND, at(0, 9), 1, 3, 4);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void adjacentGroupReservationsDoNotOverlap() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2, 3, 4);
        create(PADEL, at(0, 9), 1, 1, 2);

        create(PADEL, at(0, 10), 1, 3, 4);

        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
    }

    // ---------- Group participants ----------

    @Test
    void padelAcceptsTwoAndFourParticipants() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2, 3, 4, 5, 6);

        create(PADEL, at(0, 9), 1, 1, 2);
        create(PADEL, at(0, 12), 1, 3, 4, 5, 6);

        assertEquals(6, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(6, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 5})
    void padelRejectsInvalidParticipantCount(int size) throws Exception {
        grantVouchers(PADEL_VOUCHER, IntStream.rangeClosed(1, size).toArray());

        assertThrows(BusinessException.class,
                () -> create(PADEL, at(0, 9), 1, members(1, size)));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @ParameterizedTest
    @ValueSource(ints = {14, 32})
    void footballAcceptsMinimumAndMaximumParticipants(int size) throws Exception {
        grantVouchers(FOOTBALL_VOUCHER, IntStream.rangeClosed(1, size).toArray());

        int reservation = create(FOOTBALL, at(0, 9), 1, members(1, size));

        assertTrue(reservation > 0);
        assertEquals(size, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(size, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @ParameterizedTest
    @ValueSource(ints = {13, 33})
    void footballRejectsBelowMinimumAndAboveMaximum(int size) throws Exception {
        grantVouchers(FOOTBALL_VOUCHER, IntStream.rangeClosed(1, size).toArray());

        assertThrows(BusinessException.class,
                () -> create(FOOTBALL, at(0, 9), 1, members(1, size)));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void groupQuotaIsCheckedForEveryParticipant() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2, 3, 4);
        create(PADEL, at(0, 9), 2, 2, 3);

        assertThrows(BusinessException.class,
                () -> create(PADEL_SECOND, at(0, 14), 1, 1, 2));
        assertEquals(1, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void groupReservationIsVisibleToEveryParticipant() throws Exception {
        grantVouchers(PADEL_VOUCHER, 1, 2);
        int reservation = create(PADEL, at(0, 9), 1, 1, 2);

        assertEquals(2, count(
                "SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ?",
                reservation));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ? AND member_id = 1",
                reservation));
        assertEquals(1, count(
                "SELECT COUNT(*) FROM reservation_member WHERE reservation_id = ? AND member_id = 2",
                reservation));
    }

    // ---------- Voucher rules and atomic rejection ----------

    @Test
    void aMemberWithoutVoucherCannotReserve() throws Exception {
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 9), 1, 1));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void voucherMustMatchTheFacilityType() throws Exception {
        grantVoucher(1, GYM_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 9), 1, 1));
    }

    @Test
    void exhaustedVoucherCannotBeReused() throws Exception {
        int voucher = grantVoucher(1, POOL_VOUCHER);
        create(POOL_INDOOR, at(0, 9), 1, 1);
        create(POOL_INDOOR, at(1, 9), 1, 1);

        assertEquals(2, count("SELECT COUNT(*) FROM voucher_use WHERE voucher_id = ?", voucher));
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(2, 9), 1, 1));
        assertEquals(2, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void groupIsRejectedAtomicallyWhenOneMemberLacksVoucher() throws Exception {
        grantVoucher(1, PADEL_VOUCHER);

        assertThrows(BusinessException.class,
                () -> create(PADEL, at(0, 9), 1, 1, 2));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation_member"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use"));
    }

    @Test
    void vouchersDoNotExpireDueToPurchaseDate() throws Exception {
        int voucher = grantVoucher(1, POOL_VOUCHER);
        sql("UPDATE voucher_purchase SET purchased_at = ? WHERE member_id = 1",
                Timestamp.valueOf(LocalDateTime.of(2015, 1, 1, 12, 0)));

        create(POOL_INDOOR, at(0, 9), 1, 1);

        assertEquals(1, count("SELECT COUNT(*) FROM voucher_use WHERE voucher_id = ?", voucher));
    }

    // ---------- Invalid dates, times and parameters ----------

    @Test
    void pastDateIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, LocalDateTime.now().minusDays(1), 1, 1));
    }

    @Test
    void sundayIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, monday.plusDays(6).atTime(9, 0), 1, 1));
    }

    @Test
    void openingHoursAreRespected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 7), 1, 1));
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 19), 2, 1));
        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
    }

    @Test
    void moreThanTwoHoursInOneBookingIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR, at(0, 9), 3, 1));
    }

    @Test
    void duplicatedMembersAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new CreateReservation(PADEL, at(0, 9), 1, List.of(1, 1)));
    }

    @Test
    void unsupportedFacilityTypeIsRejected() throws Exception {
        grantVoucher(1, POOL_VOUCHER);
        assertThrows(BusinessException.class,
                () -> create(TENNIS, at(0, 9), 1, 1));
    }


    @ParameterizedTest
    @ValueSource(strings = {"09:30", "09:00:01", "09:00:00.100"})
    void reservationMustStartOnTheHour(String time) throws Exception {
        grantVoucher(1, POOL_VOUCHER);

        assertThrows(BusinessException.class,
                () -> create(POOL_INDOOR,
                        LocalDateTime.of(monday, java.time.LocalTime.parse(time)),
                        1, 1));

        assertEquals(0, count("SELECT COUNT(*) FROM reservation"));
        assertEquals(0, count("SELECT COUNT(*) FROM voucher_use"));
    }


    // ---------- Test setup helpers ----------

    private LocalDateTime at(int daysAfterMonday, int hour) {
        return monday.plusDays(daysAfterMonday).atTime(hour, 0);
    }

    private int create(int facilityId, LocalDateTime start, int hours,
            int... memberIds) throws Exception {
        return new CreateReservation(
                facilityId, start, hours, boxed(memberIds)).execute(conn);
    }

    private List<Integer> boxed(int... ids) {
        return Arrays.stream(ids).boxed().toList();
    }

    private int[] members(int first, int size) {
        return IntStream.range(first, first + size).toArray();
    }

    private void addFacility(int id, String name, String type, int capacity)
            throws Exception {
        sql("INSERT INTO facility(id, name, type, team_id, capacity) "
                        + "VALUES (?, ?, ?, 1, ?)",
                id, name, type, capacity);
    }

    private void addVoucherType(int id, String facilityType) throws Exception {
        sql("INSERT INTO voucher_type(id, name, facility_type, price, included_uses) "
                        + "VALUES (?, ?, ?, 10.00, 2)",
                id, "Bono de " + facilityType, facilityType);
    }

    private void grantVouchers(int voucherType, int... members) throws Exception {
        for (int member : members) {
            grantVoucher(member, voucherType);
        }
    }

    private int grantVoucher(int memberId, int voucherType) throws Exception {
        int purchase = insertAndGetId(
                "INSERT INTO voucher_purchase "
                        + "(member_id, subtotal, quantity_discount_pct, "
                        + "member_discount_pct, total_paid) VALUES (?, 10.00, 0, 0, 10.00)",
                memberId);
        return insertAndGetId(
                "INSERT INTO voucher(purchase_id, voucher_type_id, unit_price) "
                        + "VALUES (?, ?, 10.00)", purchase, voucherType);
    }

    private int insertAndGetId(String query, Object... args) throws Exception {
        try (PreparedStatement statement = conn.prepareStatement(
                query, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            assertEquals(1, statement.executeUpdate());
            try (ResultSet keys = statement.getGeneratedKeys()) {
                assertTrue(keys.next());
                return keys.getInt(1);
            }
        }
    }

    private void sql(String query, Object... args) throws Exception {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            statement.executeUpdate();
        }
    }

    private int count(String query, Object... args) throws Exception {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next());
                return result.getInt(1);
            }
        }
    }
}
