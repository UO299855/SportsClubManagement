package ips.clubmanagement.incident;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.model.service.incident.commands.FindIncidentDetailsForAdmin;
import ips.clubmanagement.model.service.incident.commands.FindIncidentsForAdmin;
import ips.clubmanagement.model.service.incident.commands.FindReassignmentsForAdmin;
import ips.clubmanagement.model.service.incident.commands.ReassignIncident;

/**
 * HU 35922 - Consultar y reasignar incidencias.
 * Real JDBC integration tests with an isolated H2 database per test.
 * No production data is modified.
 */
class TestHU35922ConsultarReasignar {

    private static final int ADMIN = 1;
    private static final int ANA = 2;
    private static final int BRUNO = 3;
    private static final int CARLOS = 4;
    private static final int ELENA = 5;
    private static final int FERNANDO = 6;
    private static final int INACTIVE = 7;
    private static final int INACTIVE_ADMIN = 8;

    private Connection conn;
    private LocalDateTime base;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(
                "jdbc:h2:mem:hu35922_" + UUID.randomUUID() + ";MODE=MySQL");
        try (var reader = Files.newBufferedReader(
                Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reader);
        }
        sql("INSERT INTO team(id,name) VALUES (1,'Equipo A'), (2,'Equipo B')");
        employee(ADMIN, "Administrador", "ADMIN", true, null);
        employee(ANA, "Ana", "EMPLOYEE", true, 1);
        employee(BRUNO, "Bruno", "EMPLOYEE", true, 1);
        employee(CARLOS, "Carlos", "EMPLOYEE", true, 1);
        employee(ELENA, "Elena", "EMPLOYEE", true, 2);
        employee(FERNANDO, "Fernando", "EMPLOYEE", true, 2);
        employee(INACTIVE, "Inactivo", "EMPLOYEE", false, 1);
        employee(INACTIVE_ADMIN, "Admin inactivo", "ADMIN", false, null);

        sql("INSERT INTO facility(id,name,type,team_id,capacity) VALUES "
                        + "(1,'Piscina','POOL',1,30), (2,'Gimnasio','GYM',2,40)");

        // Anclar la fixture al inicio del día evita que plusHours(1) cruce
        // de fecha cuando la prueba se ejecuta cerca de medianoche.
        base = LocalDate.now().minusDays(5).atStartOfDay();
        incident(1, 1, ANA, BRUNO, "FACILITIES", "ASSIGNED", base.plusHours(1));
        incident(2, 1, ANA, BRUNO, "PLATFORM", "PENDING_REPLY", base.plusDays(1));
        incident(3, 1, ANA, null, "OTHER", "OPEN", base.plusDays(2));
        incident(4, 1, ANA, BRUNO, "FACILITIES", "CLOSED", base.plusDays(3));
        incident(5, 2, ELENA, FERNANDO, "ECONOMIC", "ASSIGNED", base.plusDays(4));
        conn.setAutoCommit(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) {
            conn.rollback();
            conn.close();
        }
    }

    // ---------- List, filters, details ----------

    @Test
    void defaultListShowsMostRecentFirst() throws Exception {
        var list = list(null, null, null, null);
        assertEquals(5, list.size());
        assertEquals(5, list.get(0).id());
        assertEquals(1, list.get(4).id());
    }

    @Test
    void unfilteredListShowsOnlyTenButFilteredListShowsAll() throws Exception {
        for (int id = 6; id <= 16; id++) {
            incident(id, 1, ANA, BRUNO, "FACILITIES", "ASSIGNED",
                    base.plusDays(4).plusMinutes(id));
        }
        var defaultList = list(null, null, null, null);
        assertEquals(10, defaultList.size());
        assertEquals(16, defaultList.get(0).id());
        assertEquals(7, defaultList.get(9).id());
        assertEquals(13, list(null, IncidentType.FACILITIES, null, null).size());
    }

    @Test
    void dateFilterUsesOnlyTheSelectedDay() throws Exception {
        var list = list(base.plusDays(1).toLocalDate(), null, null, null);
        assertEquals(1, list.size());
        assertEquals(2, list.get(0).id());
    }

    @Test
    void typeCreatorAndAssigneeFiltersCanBeCombined() throws Exception {
        var list = list(null, IncidentType.FACILITIES, ANA, BRUNO);
        assertEquals(2, list.size());
        assertTrue(list.stream().allMatch(item -> item.creatorId() == ANA));
        assertTrue(list.stream().allMatch(item -> item.assigneeId() == BRUNO));
        assertTrue(list.stream().allMatch(item -> "FACILITIES".equals(item.type())));
    }

    @Test
    void filtersWithoutMatchesReturnAnEmptyList() throws Exception {
        assertTrue(list(null, IncidentType.ECONOMIC, ANA, BRUNO).isEmpty());
        assertTrue(list(base.plusYears(10).toLocalDate(), null, null, null).isEmpty());
    }

    @Test
    void detailsIncludeDescriptionCreatorResponsibleAndFacility() throws Exception {
        var details = new FindIncidentDetailsForAdmin(ADMIN, 1).execute(conn);
        assertEquals(1, details.id());
        assertEquals("Piscina", details.facilityName());
        assertEquals("Ana", details.creatorName());
        assertEquals("Bruno", details.assigneeName());
        assertEquals("Descripcion 1", details.description());
        assertEquals("ASSIGNED", details.status());
    }

    @Test
    void noReassignmentHistoryReturnsAnEmptyList() throws Exception {
        assertTrue(new FindReassignmentsForAdmin(ADMIN, 1)
                .execute(conn).isEmpty());
    }

    // ---------- Reassignment and history ----------

    @Test
    void assignedIncidentCanChangeResponsibleWithoutChangingStatus() throws Exception {
        reassign(1, CARLOS);
        assertEquals(CARLOS, number("SELECT assignee_id FROM incident WHERE id=1"));
        assertEquals("ASSIGNED", string("SELECT status FROM incident WHERE id=1"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=1 AND change_type='REASSIGNMENT'"));
        assertEquals(0, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=1 AND change_type='STATUS'"));
        assertEquals(1, count("SELECT COUNT(*) FROM notification "
                + "WHERE recipient_id=4 AND incident_id=1 AND type='REASSIGNMENT'"));
    }

    @Test
    void pendingReplyKeepsItsStatusWhenReassigned() throws Exception {
        reassign(2, ANA);
        assertEquals(ANA, number("SELECT assignee_id FROM incident WHERE id=2"));
        assertEquals("PENDING_REPLY", string("SELECT status FROM incident WHERE id=2"));
        assertEquals(1, count("SELECT COUNT(*) FROM notification "
                + "WHERE recipient_id=2 AND incident_id=2"));
    }

    @Test
    void openWithoutResponsibleBecomesAssignedAndCreatesTwoHistoryEntries() throws Exception {
        reassign(3, CARLOS);
        assertEquals(CARLOS, number("SELECT assignee_id FROM incident WHERE id=3"));
        assertEquals("ASSIGNED", string("SELECT status FROM incident WHERE id=3"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=3 AND change_type='REASSIGNMENT'"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=3 AND change_type='STATUS' "
                + "AND previous_value='OPEN' AND new_value='ASSIGNED'"));
        assertEquals(1, count("SELECT COUNT(*) FROM notification "
                + "WHERE recipient_id=4 AND incident_id=3"));
    }

    @Test
    void unassigningAssignedIncidentReturnsItToOpen() throws Exception {
        reassign(1, null);
        assertEquals(0, count("SELECT COUNT(*) FROM incident "
                + "WHERE id=1 AND assignee_id IS NOT NULL"));
        assertEquals("OPEN", string("SELECT status FROM incident WHERE id=1"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=1 AND change_type='STATUS' "
                + "AND previous_value='ASSIGNED' AND new_value='OPEN'"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=1 AND change_type='REASSIGNMENT' "
                + "AND previous_value='3' AND new_value IS NULL"));
        assertEquals(0, count("SELECT COUNT(*) FROM notification WHERE incident_id=1"));
    }

    @Test
    void unassigningPendingReplyAlsoReturnsItToOpen() throws Exception {
        reassign(2, null);
        assertEquals("OPEN", string("SELECT status FROM incident WHERE id=2"));
        assertEquals(1, count("SELECT COUNT(*) FROM incident_history "
                + "WHERE incident_id=2 AND change_type='STATUS' "
                + "AND previous_value='PENDING_REPLY' AND new_value='OPEN'"));
    }

    @Test
    void aReassignedHistoryContainsPreviousAndNewResponsiblesInOrder() throws Exception {
        reassign(1, CARLOS);
        reassign(1, ANA);
        var history = new FindReassignmentsForAdmin(ADMIN, 1).execute(conn);
        assertEquals(2, history.size());
        assertEquals("4", history.get(0).previousValue());
        assertEquals("2", history.get(0).newValue());
        assertEquals("3", history.get(1).previousValue());
        assertEquals("4", history.get(1).newValue());
        assertEquals(ADMIN, history.get(0).authorId());
        assertEquals("Administrador", history.get(0).authorName());
    }

    // ---------- Invalid operations ----------

    @Test
    void closedIncidentsCannotBeReassignedOrUnassigned() throws Exception {
        assertThrows(IllegalStateException.class, () -> reassign(4, CARLOS));
        assertThrows(IllegalStateException.class, () -> reassign(4, null));
        assertEquals(BRUNO, number("SELECT assignee_id FROM incident WHERE id=4"));
        assertEquals(0, count("SELECT COUNT(*) FROM incident_history WHERE incident_id=4"));
    }

    @Test
    void sameResponsibleCannotBeSelectedAgain() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> reassign(1, BRUNO));
        assertEquals(0, count("SELECT COUNT(*) FROM incident_history WHERE incident_id=1"));
    }

    @Test
    void cannotReassignToAnEmployeeFromAnotherTeam() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> reassign(1, ELENA));
        assertEquals(BRUNO, number("SELECT assignee_id FROM incident WHERE id=1"));
    }

    @Test
    void cannotReassignToInactiveOrNonexistentEmployee() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> reassign(1, INACTIVE));
        assertThrows(IllegalArgumentException.class, () -> reassign(1, 9999));
        assertEquals(0, count("SELECT COUNT(*) FROM notification WHERE incident_id=1"));
    }

    @Test
    void unassigningAnAlreadyUnassignedIncidentIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> reassign(3, null));
    }

    @Test
    void nonAdminCannotReadDetailsOrReassign() {
        assertThrows(IllegalArgumentException.class,
                () -> new FindIncidentsForAdmin(ANA, null, null, null, null).execute(conn));
        assertThrows(IllegalArgumentException.class,
                () -> new FindIncidentDetailsForAdmin(ANA, 1).execute(conn));
        assertThrows(IllegalArgumentException.class, () -> reassignAs(ANA, 1, CARLOS));
    }

    @Test
    void inactiveAdminCannotReassign() {
        assertThrows(IllegalArgumentException.class,
                () -> reassignAs(INACTIVE_ADMIN, 1, CARLOS));
    }

    @Test
    void invalidIdsAndMissingIncidentAreRejected() throws Exception {
        assertThrows(IllegalArgumentException.class, () -> reassignAs(ADMIN, 99999, ANA));
        assertThrows(IllegalArgumentException.class, () -> reassignAs(0, 1, ANA));
        assertThrows(IllegalArgumentException.class,
                () -> new FindIncidentDetailsForAdmin(ADMIN, 99999).execute(conn));
        assertEquals(0, count("SELECT COUNT(*) FROM incident_history"));
    }

    // ---------- Test fixtures ----------

    private List<ips.clubmanagement.db.tdg.incident.IncidentGateway.AdminIncidentDto> list(
            java.time.LocalDate date, IncidentType type,
            Integer creatorId, Integer assigneeId) throws Exception {
        return new FindIncidentsForAdmin(ADMIN, date, type, creatorId, assigneeId)
                .execute(conn);
    }

    private void reassign(int incidentId, Integer newEmployeeId) throws Exception {
        reassignAs(ADMIN, incidentId, newEmployeeId);
    }

    private void reassignAs(int adminId, int incidentId, Integer newEmployeeId)
            throws Exception {
        new ReassignIncident(adminId, incidentId, newEmployeeId).execute(conn);
    }

    private void employee(int id, String name, String role,
            boolean active, Integer teamId) throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active,team_id) "
                + "VALUES (?,?,?,?,?)", id, name, role, active, teamId);
    }

    private void incident(int id, int facilityId, int creatorId,
            Integer assigneeId, String type, String status,
            LocalDateTime when) throws Exception {
        sql("INSERT INTO incident(id,facility_id,creator_id,assignee_id,"
                        + "type,status,description,created_at) "
                        + "VALUES (?,?,?,?,?,?,?,?)",
                id, facilityId, creatorId, assigneeId, type, status,
                "Descripcion " + id, Timestamp.valueOf(when));
    }

    private void sql(String query, Object... args) throws Exception {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            statement.executeUpdate();
        }
    }

    private int count(String query) throws Exception {
        try (Statement statement = conn.createStatement();
             ResultSet result = statement.executeQuery(query)) {
            assertTrue(result.next());
            return result.getInt(1);
        }
    }

    private int number(String query) throws Exception {
        return count(query);
    }

    private String string(String query) throws Exception {
        try (Statement statement = conn.createStatement();
             ResultSet result = statement.executeQuery(query)) {
            assertTrue(result.next());
            return result.getString(1);
        }
    }
}
