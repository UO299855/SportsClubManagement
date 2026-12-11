package clubmanagement.incident;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.incident.IncidentType;
import clubmanagement.model.service.incident.IncidentService;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HU 34905 - Gestionar el estado de mis incidencias asignadas.
 *
 * Sigue el estilo de los tests de la HU 34904: JUnit parametrizado,
 * un escenario por ejecucion sobre una base H2 en memoria recreada.
 *
 * Los tests de persistencia verifican comentarios e historial por separado;
 * la visualizacion conjunta en Swing requiere ademas una prueba de UI.
 */
public class TestHU34905 {

    private static final int CREATOR = 3;       // Bruno
    private static final int ASSIGNEE = 2;      // Ana (primer turno disponible)
    private static final int OUTSIDER = 1;      // Admin, no participa
    private static final String ORIGINAL = "Fuga de agua original";

    @ParameterizedTest(name = "HU34905 - {0}")
    @ValueSource(strings = {
            "closeNullResolution",
            "closeBlankResolution",
            "closeInvalidIds",
            "closeAlreadyClosed",
            "requestNullMessage",
            "requestBlankMessage",
            "requestInvalidIds",
            "responseInvalidText",
            "historyAllTransitions",
            "historyAndCommentsPermissions",
            "historyAndCommentsInvalidIds",
            "listAssignedInvalidEmployee",
            "reassignedEmployeePermissions"
    })
    void hu34905(String scenario) throws Exception {
        run(scenario);
    }

    /** Ejecuta el escenario en el mismo proceso, con la BD H2 en memoria recreada. */
    static void run(String scenario) throws Exception {
        AppDatabase db = new AppDatabase();
        db.createDatabase(false);
        seed(db);
        IncidentService service = Factories.service.forIncident();

        switch (scenario) {
            case "closeNullResolution" -> {
                int id = newIncident(service);
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.closeIncident(id, ASSIGNEE, null));
            }
            case "closeBlankResolution" -> {
                int id = newIncident(service);
                for (String blank : List.of("", "  ", "\n\t  ")) {
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.closeIncident(id, ASSIGNEE, blank));
                }
            }
            case "closeInvalidIds" -> {
                int id = newIncident(service);
                for (int badId : new int[]{0, -1}) {
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.closeIncident(badId, ASSIGNEE, "OK"));
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.closeIncident(id, badId, "OK"));
                }
            }
            case "closeAlreadyClosed" -> {
                int id = newIncident(service);
                service.closeIncident(id, ASSIGNEE, "Resuelta");
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "Otra resolucion"));
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "Otra pregunta"));
            }
            case "requestNullMessage" -> {
                int id = newIncident(service);
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, null));
            }
            case "requestBlankMessage" -> {
                int id = newIncident(service);
                for (String blank : List.of("", "   ", "\n\t ")) {
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.requestIncidentDetails(id, ASSIGNEE, blank));
                }
            }
            case "requestInvalidIds" -> {
                int id = newIncident(service);
                for (int badId : new int[]{0, -1}) {
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.requestIncidentDetails(badId, ASSIGNEE, "Pregunta"));
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.requestIncidentDetails(id, badId, "Pregunta"));
                }
            }
            case "responseInvalidText" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.addComment(id, CREATOR, null));
                for (String blank : List.of("", "  ", "\n  ")) {
                    assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                            () -> service.addComment(id, CREATOR, blank));
                }
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.addComment(id, 0, "Respuesta"));
            }
            case "historyAllTransitions" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                service.addComment(id, CREATOR, "Respuesta");
                service.closeIncident(id, ASSIGNEE, "Resolucion");
                List<Object[]> h = history(db, id);
                assertEquals(5, h.size());
                assertChange(h.get(2), ASSIGNEE, "STATUS", "ASSIGNED", "PENDING_REPLY");
                assertChange(h.get(3), CREATOR, "STATUS", "PENDING_REPLY", "ASSIGNED");
                assertChange(h.get(4), ASSIGNEE, "STATUS", "ASSIGNED", "CLOSED");
                assertEquals(3, comments(db, id).size());
                assertEquals(5, service.findIncidentHistory(id, CREATOR).size());
                assertEquals(5, service.findIncidentHistory(id, ASSIGNEE).size());
            }
            case "historyAndCommentsPermissions" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                for (int allowed : new int[]{CREATOR, ASSIGNEE}) {
                    assertEquals(3, service.findIncidentHistory(id, allowed).size());
                    assertEquals(1, service.findIncidentComments(id, allowed).size());
                }
                for (int forbidden : new int[]{OUTSIDER, 4, 5}) {
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentHistory(id, forbidden));
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentComments(id, forbidden));
                }
                assertEquals("PENDING_REPLY", status(db, id));
                assertEquals(1, comments(db, id).size());
            }
            case "historyAndCommentsInvalidIds" -> {
                int id = newIncident(service);
                for (int bad : new int[]{0, -1}) {
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentHistory(bad, CREATOR));
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentComments(bad, CREATOR));
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentHistory(id, bad));
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentComments(id, bad));
                }
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentHistory(99999, CREATOR));
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentComments(99999, CREATOR));
            }
            case "listAssignedInvalidEmployee" -> {
                for (int employee : new int[]{0, -1, 4, 99999}) {
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentsAssignedTo(employee));
                }
                assertTrue(service.findIncidentsAssignedTo(ASSIGNEE).isEmpty());
            }

            // FALLO EN EL HISTORICO AL RESPONDER: SE REVIERTEN COMENTARIO Y ESTADO

            // DTO DE LA LISTA DE ASIGNACIONES Y SU AUTOR REAL

            // COMENTARIOS Y CAMBIOS DEVUELVEN NOMBRES, AUTORES Y FECHAS

            // LA LISTA DE ASIGNADAS REFLEJA LOS CAMBIOS DE ESTADO

            // QUIEN DEJA DE SER EL ASIGNADO NO DEBE PODER OPERAR SOBRE EL CASO
            case "reassignedEmployeePermissions" -> {
                int id = newIncident(service);
                update(db, "UPDATE incident SET assignee_id=? WHERE id=?", CREATOR, id);
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "Fuera de mi equipo"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "No me corresponde"));
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentComments(id, ASSIGNEE));
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentHistory(id, ASSIGNEE));
                assertTrue(service.findIncidentsAssignedTo(ASSIGNEE).isEmpty());
                assertEquals(id, service.findIncidentsAssignedTo(CREATOR).get(0).id());
            }

            // CERRAR NO SUPRIME LA INCIDENCIA NI EL HISTORICO DEL ASIGNADO

            // EL COMENTARIO LIBRE CONSERVA SU TEXTO SIN MODIFICAR LA DESCRIPCION

            // SOLICITAR DETALLES NO MODIFICA DESCRIPCION NI COMENTARIOS ANTERIORES

            // CERRAR DEBE AÑADIR SU RESOLUCION SIN BORRAR LA CONVERSACION

            // CADA ASIGNADO SOLO GESTIONA SUS PROPIAS INCIDENCIAS

            // LECTURAS RECHAZADAS NUNCA DEBEN MODIFICAR EL ESTADO DE LA BD

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + scenario);
        }
    }

    private static int newIncident(IncidentService service) {
        return service.createIncident(CREATOR, 1, IncidentType.OTHER, ORIGINAL);
    }

    private static void assertComment(Object[] row, int authorId, String text) {
        assertEquals(authorId, number(row[1]));
        assertEquals(text, row[3]);
        assertNotNull(row[4]);
    }

    private static void assertChange(Object[] row, Integer authorId,
                                     String type, String before, String after) {
        assertEquals(type, row[1]);
        assertEquals(before, row[2]);
        assertEquals(after, row[3]);
        if (authorId == null) {
            assertNull(row[4]);
        } else {
            assertEquals(authorId.intValue(), number(row[4]));
        }
        assertNotNull(row[6]);
    }

    private static void checkChronological(List<Object[]> rows, int dateIndex) {
        for (int i = 1; i < rows.size(); i++) {
            Date previous = (Date) rows.get(i - 1)[dateIndex];
            Date current = (Date) rows.get(i)[dateIndex];
            assertFalse(current.before(previous), "Fechas fuera de orden");
        }
    }

    @FunctionalInterface
    private interface Action { void run(); }

    private static void assertRejectedUnchanged(AppDatabase db, int id,
                                                Class<? extends Throwable> exception, Action action)
            throws SQLException {
        String oldStatus = status(db, id);
        String oldDescription = description(db, id);
        int oldComments = comments(db, id).size();
        int oldHistory = history(db, id).size();
        assertThrows(exception, action::run);
        assertEquals(oldStatus, status(db, id));
        assertEquals(oldDescription, description(db, id));
        assertEquals(oldComments, comments(db, id).size());
        assertEquals(oldHistory, history(db, id).size());
    }

    private static void seed(AppDatabase db) throws SQLException {
        update(db, "INSERT INTO team(id,name) VALUES "
                + "(1,'Equipo 1'),(2,'Equipo 2')");
        update(db, "INSERT INTO employee(id,name,role,is_active,team_id) VALUES "
                + "(1,'Admin','ADMIN',TRUE,1),"
                + "(2,'Ana','EMPLOYEE',TRUE,1),"
                + "(3,'Bruno','EMPLOYEE',TRUE,1),"
                + "(4,'Inactivo','EMPLOYEE',FALSE,1),"
                + "(5,'Otro equipo','EMPLOYEE',TRUE,2)");
        update(db, "INSERT INTO facility(id,name,type,team_id) VALUES "
                + "(1,'Pool','POOL',1),(2,'Gym','GYM',1)");
        insertSchedule(db, 2);
        insertSchedule(db, 3);
        insertSchedule(db, 5);
    }

    private static void insertSchedule(AppDatabase db, int employeeId)
            throws SQLException {
        update(db, "INSERT INTO schedule (employee_id,start_date,end_date,"
                + "shift_type,monday_start,tuesday_start,wednesday_start,"
                + "thursday_start,friday_start,saturday_start,sunday_start) "
                + "VALUES (?,DATEADD('DAY',-7,CURRENT_DATE),"
                + "DATEADD('DAY',30,CURRENT_DATE),'MORNING',"
                + "'08:00:00','08:00:00','08:00:00','08:00:00',"
                + "'08:00:00','08:00:00','08:00:00')", employeeId);
    }

    private static void update(AppDatabase db, String sql, Object... values)
            throws SQLException {
        try (Connection conn = db.getConnection()) {
            new QueryRunner().update(conn, sql, values);
            conn.commit();
        }
    }

    private static List<Object[]> query(AppDatabase db, String sql,
                                        Object... values) throws SQLException {
        try (Connection conn = db.getConnection()) {
            return new QueryRunner().query(conn, sql,
                    new ArrayListHandler(), values);
        }
    }

    private static Object[] single(AppDatabase db, String sql,
                                   Object... values) throws SQLException {
        List<Object[]> rows = query(db, sql, values);
        assertEquals(1, rows.size(), "Se esperaba exactamente una fila: " + sql);
        return rows.get(0);
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }

    private static int count(AppDatabase db, String table) throws SQLException {
        return number(single(db, "SELECT COUNT(*) FROM " + table)[0]);
    }

    private static String status(AppDatabase db, int id) throws SQLException {
        return (String) single(db,
                "SELECT status FROM incident WHERE id=?", id)[0];
    }

    private static String description(AppDatabase db, int id)
            throws SQLException {
        return (String) single(db,
                "SELECT description FROM incident WHERE id=?", id)[0];
    }

    private static int assignee(AppDatabase db, int id) throws SQLException {
        return number(single(db,
                "SELECT assignee_id FROM incident WHERE id=?", id)[0]);
    }

    private static List<Object[]> history(AppDatabase db, int id)
            throws SQLException {
        return query(db, "SELECT id,change_type,previous_value,new_value,"
                + "author_id,(SELECT name FROM employee WHERE id=author_id),"
                + "created_at FROM incident_history WHERE incident_id=? "
                + "ORDER BY created_at,id", id);
    }

    private static List<Object[]> comments(AppDatabase db, int id)
            throws SQLException {
        return query(db, "SELECT id,author_id,"
                + "(SELECT name FROM employee WHERE id=author_id),"
                + "content,created_at FROM incident_comment WHERE incident_id=? "
                + "ORDER BY created_at,id", id);
    }

    private static Object[] last(List<Object[]> rows) {
        return rows.get(rows.size() - 1);
    }
}
