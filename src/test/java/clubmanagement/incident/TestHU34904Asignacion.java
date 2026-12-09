package clubmanagement.incident;

import clubmanagement.db.AppDatabase;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.incident.IncidentType;
import clubmanagement.model.service.incident.IncidentService;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Time;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración de la asignación automática de la HU 34904.
 * Cada escenario se ejecuta en el mismo proceso sobre una BD H2 en memoria recreada.
 */
public class TestHU34904Asignacion {

    @ParameterizedTest(name = "Asignación HU34904 - {0}")
    @ValueSource(strings = {
            "sameStartAndSameLoad",
            "lessPendingEvenAcrossFacilities",
            "pendingReplyCounts",
            "closedAndOpenDoNotCount",
            "onlyMaintenanceTeam",
            "inactiveAndAdminExcluded",
            "employeeWithoutSchedule",
            "shiftStartsWithin24Hours",
            "shiftOutside24Hours",
            "alreadyWorking",
            "shiftAlreadyFinished",
            "noEligibleEmployee",
            "assignmentBalancesNewIncidents",
            "duplicateDoesNotReassign"
    })
    void assignment(String scenario) throws Exception {
        run(scenario);
    }

    /** Ejecuta el escenario en el mismo proceso, con la BD H2 en memoria recreada. */
    static void run(String scenario) throws Exception {
        AppDatabase db = new AppDatabase();
        db.createDatabase(false);
        seed(db);

        IncidentService service = Factories.service.forIncident();

        switch (scenario) {
            case "sameStartAndSameLoad" -> {
                // Ana y Bruno comienzan a la misma hora, ambos con cero pendientes.
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 2); // Desempate por menor ID (SQL actual).
            }
            case "lessPendingEvenAcrossFacilities" -> {
                // Ana tiene una pendiente en otra instalación de su mismo equipo.
                seedIncident(db, 2, 2, "ASSIGNED");
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "pendingReplyCounts" -> {
                seedIncident(db, 2, 2, "PENDING_REPLY");
                seedIncident(db, 3, 1, "CLOSED");
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "closedAndOpenDoNotCount" -> {
                seedIncident(db, 2, 1, "CLOSED");
                seedIncident(db, 2, 2, "OPEN");
                seedIncident(db, 3, 1, "ASSIGNED");
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 2);
            }
            case "onlyMaintenanceTeam" -> {
                // La instalación 3 pertenece al equipo 2: solo Marta es candidata.
                int id = create(service, 3, IncidentType.FACILITIES);
                assertAssignment(db, id, 4);
            }
            case "inactiveAndAdminExcluded" -> {
                // El administrador y el empleado inactivo tienen turno y equipo.
                update(db, "UPDATE employee SET is_active=FALSE WHERE id=2");
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "employeeWithoutSchedule" -> {
                update(db, "DELETE FROM schedule WHERE employee_id=2");
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "shiftStartsWithin24Hours" -> {
                update(db, "DELETE FROM schedule WHERE employee_id IN (2,3)");
                insertSchedule(db, 2, LocalDateTime.now().plusHours(25));
                insertSchedule(db, 3, LocalDateTime.now().plusHours(23));
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "shiftOutside24Hours" -> {
                update(db, "DELETE FROM schedule WHERE employee_id IN (2,3)");
                insertSchedule(db, 2, LocalDateTime.now().plusHours(25));
                insertSchedule(db, 3, LocalDateTime.now().plusHours(26));
                assertThrows(IllegalStateException.class,
                        () -> create(service, 1, IncidentType.FACILITIES));
                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_history"));
            }
            case "alreadyWorking" -> {
                update(db, "DELETE FROM schedule WHERE employee_id IN (2,3)");
                insertSchedule(db, 2, LocalDateTime.now().minusHours(3));
                insertSchedule(db, 3, LocalDateTime.now().plusHours(26));
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 2);
            }
            case "shiftAlreadyFinished" -> {
                update(db, "DELETE FROM schedule WHERE employee_id IN (2,3)");
                insertSchedule(db, 2, LocalDateTime.now().minusHours(12));
                insertSchedule(db, 3, LocalDateTime.now().plusHours(2));
                int id = create(service, 1, IncidentType.FACILITIES);
                assertAssignment(db, id, 3);
            }
            case "noEligibleEmployee" -> {
                update(db, "UPDATE employee SET is_active=FALSE WHERE id IN (2,3)");
                assertThrows(IllegalStateException.class,
                        () -> create(service, 1, IncidentType.FACILITIES));
                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_history"));
            }
            case "assignmentBalancesNewIncidents" -> {
                int first = create(service, 1, IncidentType.FACILITIES);
                int second = create(service, 2, IncidentType.FACILITIES);
                int third = create(service, 1, IncidentType.PLATFORM);
                assertAssignment(db, first, 2);
                assertAssignment(db, second, 3);
                assertAssignment(db, third, 2);
            }
            case "duplicateDoesNotReassign" -> {
                int first = create(service, 1, IncidentType.FACILITIES);
                int duplicate = service.createIncident(
                        7, 1, IncidentType.FACILITIES, "Aviso duplicado"
                );
                assertEquals(first, duplicate);
                assertAssignment(db, first, 2);
                assertEquals(1, count(db, "incident"));
                assertEquals(2, count(db, "incident_history"));
                assertEquals(1, count(db, "incident_comment"));
            }
            default -> throw new IllegalArgumentException("Escenario desconocido: " + scenario);
        }
    }

    private static void seed(AppDatabase db) throws SQLException {
        update(db, "INSERT INTO team(id,name) VALUES (1,'Equipo 1'),(2,'Equipo 2')");
        update(db, "INSERT INTO employee(id,name,role,is_active,team_id) VALUES "
                + "(1,'Admin','ADMIN',TRUE,1),"
                + "(2,'Ana','EMPLOYEE',TRUE,1),"
                + "(3,'Bruno','EMPLOYEE',TRUE,1),"
                + "(4,'Marta','EMPLOYEE',TRUE,2),"
                + "(5,'Inactivo','EMPLOYEE',FALSE,1),"
                + "(6,'Sin equipo','EMPLOYEE',TRUE,NULL),"
                + "(7,'Creador','EMPLOYEE',TRUE,NULL)");
        update(db, "INSERT INTO facility(id,name,type,team_id) VALUES "
                + "(1,'Piscina','POOL',1),"
                + "(2,'Gimnasio','GYM',1),"
                + "(3,'Pista','TENNIS_COURT',2)");

        // Todos arrancan en 2 horas (incluidos admin e inactivo).
        LocalDateTime shift = LocalDateTime.now().plusHours(2);
        for (int employeeId : new int[]{1, 2, 3, 4, 5}) {
            insertSchedule(db, employeeId, shift);
        }
    }

    private static void insertSchedule(AppDatabase db, int employeeId,
                                       LocalDateTime start) throws SQLException {
        Object[] dayStarts = new Object[7];
        dayStarts[start.getDayOfWeek().getValue() - 1] = Time.valueOf(start.toLocalTime().withNano(0));

        update(db,
                "INSERT INTO schedule(employee_id,start_date,end_date,shift_type,"
                        + "monday_start,tuesday_start,wednesday_start,thursday_start,"
                        + "friday_start,saturday_start,sunday_start) "
                        + "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                employeeId,
                Date.valueOf(start.toLocalDate()),
                Date.valueOf(start.toLocalDate()),
                "FULL_TIME",
                dayStarts[0], dayStarts[1], dayStarts[2], dayStarts[3],
                dayStarts[4], dayStarts[5], dayStarts[6]
        );
    }

    private static int create(IncidentService service, int facilityId, IncidentType type) {
        return service.createIncident(7, facilityId, type, "Incidencia de prueba");
    }

    private static void seedIncident(AppDatabase db, int assigneeId,
                                     int facilityId, String status) throws SQLException {
        update(db,
                "INSERT INTO incident(facility_id,creator_id,assignee_id,"
                        + "type,status,description,created_at) "
                        + "VALUES (?,7,?,'OTHER',?,'Incidencia anterior',CURRENT_TIMESTAMP)",
                facilityId, assigneeId, status
        );
    }

    private static void assertAssignment(AppDatabase db, int incidentId,
                                         int expectedEmployeeId) throws SQLException {
        Object[] incident = single(db,
                "SELECT assignee_id,status FROM incident WHERE id=?", incidentId);
        assertEquals(expectedEmployeeId, ((Number) incident[0]).intValue());
        assertEquals("ASSIGNED", incident[1]);

        Object[] history = single(db,
                "SELECT author_id,previous_value,new_value FROM incident_history "
                        + "WHERE incident_id=? AND change_type='ASSIGNMENT'", incidentId);
        assertNull(history[0]);
        assertNull(history[1]);
        assertEquals(String.valueOf(expectedEmployeeId), history[2]);
    }

    private static void update(AppDatabase db, String sql, Object... values) throws SQLException {
        try (Connection conn = db.getConnection()) {
            new QueryRunner().update(conn, sql, values);
            conn.commit();
        }
    }

    private static List<Object[]> query(AppDatabase db, String sql,
                                        Object... values) throws SQLException {
        try (Connection conn = db.getConnection()) {
            return new QueryRunner().query(conn, sql, new ArrayListHandler(), values);
        }
    }

    private static Object[] single(AppDatabase db, String sql,
                                   Object... values) throws SQLException {
        List<Object[]> rows = query(db, sql, values);
        assertEquals(1, rows.size(), "Se esperaba una fila: " + sql);
        return rows.get(0);
    }

    private static int count(AppDatabase db, String table) throws SQLException {
        return ((Number) single(db, "SELECT COUNT(*) FROM " + table)[0]).intValue();
    }
}
