package ips.clubmanagement.rental;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
import ips.clubmanagement.model.service.incident.commands.IssueRepairOrder;
import ips.clubmanagement.model.service.rental.RentalService.ExternalCustomerData;
import ips.clubmanagement.model.service.rental.RentalService.RentalRequest;
import ips.clubmanagement.model.service.rental.commands.CreateExternalCustomer;
import ips.clubmanagement.model.service.rental.commands.CreateRental;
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
                + "AND compensation_amount = 8.00", rentalId));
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
    }

    @Test
    void issuingRepairCancelsOverlappingRental() throws Exception {
        int rentalId = createRental(rentalDate);

        issueRepair(rentalDate);

        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'CANCELLED' AND cancellation_reason = 'OBRA' "
                + "AND cancellation_reference_id IS NOT NULL", rentalId));
        assertEquals(0, count("SELECT COUNT(*) FROM facility_rental "
                + "WHERE id = ? AND deposit_status <> 'NOT_CHARGED'", rentalId));
    }

    @Test
    void inspectionChargesDepositOnlyWhenConditionIsBad() throws Exception {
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
                + "AND deposit_status = 'NOT_CHARGED'", goodRental));
        assertEquals(1, count("SELECT COUNT(*) FROM facility_rental WHERE id = ? "
                + "AND status = 'COMPLETED' AND inspection_result = 'BAD' "
                + "AND deposit_status = 'CHARGED'", badRental));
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
}
