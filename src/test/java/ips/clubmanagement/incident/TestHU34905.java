package ips.clubmanagement.incident;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.incident.IncidentType;
import ips.clubmanagement.model.service.incident.IncidentService;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HU 34905 - Gestionar el estado de mis incidencias asignadas.
 *
 * Sigue el estilo de los tests de la HU 34904: JUnit parametrizado,
 * un proceso Java por escenario y base H2 aislada.
 *
 * Los tests de persistencia verifican comentarios e historial por separado;
 * la visualizacion conjunta en Swing requiere ademas una prueba de UI.
 */
public class TestHU34905 {

    private static final int CREATOR = 3;       // Bruno
    private static final int ASSIGNEE = 2;      // Ana (primer turno disponible)
    private static final int OUTSIDER = 1;      // Admin, no participa
    private static final String ORIGINAL = "Fuga de agua original";

    @TempDir
    Path directory;

    @ParameterizedTest(name = "HU34905 - {0}")
    @ValueSource(strings = {
            "closeSuccess",
            "closeNullResolution",
            "closeBlankResolution",
            "closeInvalidIds",
            "closeNotAssignedToEmployee",
            "closePendingReply",
            "closeAlreadyClosed",
            "closeNonexistentIncident",
            "closeFromOpen",
            "requestSuccess",
            "requestNullMessage",
            "requestBlankMessage",
            "requestInvalidIds",
            "requestNotAssignedToEmployee",
            "requestPendingReply",
            "requestClosed",
            "requestNonexistentIncident",
            "requestFromOpen",
            "creatorResponds",
            "responseOnlyByCreator",
            "responseInvalidText",
            "commentWhileAssigned",
            "multipleRequestReplyCycles",
            "descriptionNeverChanges",
            "initialAssignmentHistory",
            "historyAllTransitions",
            "historyAndCommentsPermissions",
            "historyAndCommentsInvalidIds",
            "historyAndCommentsTimestamps",
            "listAssignedIncidents",
            "listAssignedInvalidEmployee",
            "twoIncidentsAreIndependent",
            "rollbackCloseOnCommentFailure",
            "rollbackCloseOnHistoryFailure",
            "rollbackRequestOnCommentFailure",
            "rollbackRequestOnHistoryFailure",
            "commentRollbackOnHistoryFailure",
            "assignedDtoFields",
            "authorNamesAndTimestampsDto",
            "assignedListReflectsChanges",
            "reassignedEmployeePermissions",
            "closedIncidentRemainsInAssigneeList",
            "commentContentPreserved",
            "requestPreservesOriginalCommentAndDescription",
            "closePreservesPreviousComments",
            "twoAssigneesCannotActOnEachOthersCases",
            "invalidReadDoesNotChangeDatabase"
    })
    void hu34905(String scenario) throws Exception {
        Path resources = directory.resolve("src/main/resources");
        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.createDirectories(resources.resolve("queries"));

        Files.writeString(resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url=jdbc:h2:mem:hu34905;"
                        + "MODE=MySQL;DB_CLOSE_DELAY=-1\n");

        Files.copy(Path.of("src/main/resources/sqlScripts/reset.sql"),
                resources.resolve("sqlScripts/reset.sql"));
        Files.copy(Path.of("src/main/resources/sqlScripts/triggers.sql"),
                resources.resolve("sqlScripts/triggers.sql"));

        try (var stream = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path source : stream
                    .filter(p -> p.toString().endsWith(".properties"))
                    .toList()) {
                Files.copy(source, resources.resolve("queries")
                        .resolve(source.getFileName()));
            }
        }

        Path output = directory.resolve("output.txt");
        String javaExecutable = Path.of(System.getProperty("java.home"), "bin", "java")
                .toString();
        String cp = System.getProperty("surefire.test.class.path",
                System.getProperty("java.class.path"));
        String absoluteCp = Arrays.stream(cp.split(java.io.File.pathSeparator))
                .map(p -> Path.of(p).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(
                        java.io.File.pathSeparator));

        Process process = new ProcessBuilder(
                javaExecutable, "-Djava.awt.headless=true", "-cp", absoluteCp,
                TestHU34905.class.getName(), scenario)
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(output.toFile())
                .start();

        try {
            boolean finished = process.waitFor(45, TimeUnit.SECONDS);
            assertTrue(finished, "Timeout en " + scenario + ":\n"
                    + Files.readString(output));
            assertEquals(0, process.exitValue(),
                    "Error en " + scenario + ":\n" + Files.readString(output));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor();
            }
        }
    }

    public static void main(String[] args) throws Exception {
        AppDatabase db = new AppDatabase();
        db.createDatabase(false);
        seed(db);
        IncidentService service = Factories.service.forIncident();

        switch (args[0]) {
            case "closeSuccess" -> {
                int id = newIncident(service);
                service.closeIncident(id, ASSIGNEE, "  Reparada la fuga  ");
                assertEquals("CLOSED", status(db, id));
                assertEquals(ORIGINAL, description(db, id));
                assertEquals(1, comments(db, id).size());
                assertComment(comments(db, id).get(0), ASSIGNEE,
                        "Reparada la fuga");
                assertEquals(3, history(db, id).size());
                assertChange(last(history(db, id)), ASSIGNEE, "STATUS",
                        "ASSIGNED", "CLOSED");
                assertEquals(1, service.findIncidentComments(id, CREATOR).size());
                assertEquals(3, service.findIncidentHistory(id, ASSIGNEE).size());
            }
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
            case "closeNotAssignedToEmployee" -> {
                int id = newIncident(service);
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.closeIncident(id, CREATOR, "Soy el creador"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.closeIncident(id, OUTSIDER, "Soy ajeno"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.closeIncident(id, 4, "Estoy inactivo"));
            }
            case "closePendingReply" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Aclaracion");
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "No puede cerrar"));
            }
            case "closeAlreadyClosed" -> {
                int id = newIncident(service);
                service.closeIncident(id, ASSIGNEE, "Resuelta");
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "Otra resolucion"));
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "Otra pregunta"));
            }
            case "closeNonexistentIncident" -> {
                assertThrows(IllegalArgumentException.class,
                        () -> service.closeIncident(99999, ASSIGNEE, "OK"));
                assertEquals(0, count(db, "incident_comment"));
                assertEquals(0, count(db, "incident_history"));
            }
            case "closeFromOpen" -> {
                int id = newIncident(service);
                update(db, "UPDATE incident SET status='OPEN' WHERE id=?", id);
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "No procede"));
            }
            case "requestSuccess" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE,
                        "  Indica donde gotea  ");
                assertEquals("PENDING_REPLY", status(db, id));
                assertEquals(ORIGINAL, description(db, id));
                assertEquals(1, comments(db, id).size());
                assertComment(comments(db, id).get(0), ASSIGNEE,
                        "Indica donde gotea");
                assertEquals(3, history(db, id).size());
                assertChange(last(history(db, id)), ASSIGNEE, "STATUS",
                        "ASSIGNED", "PENDING_REPLY");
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
            case "requestNotAssignedToEmployee" -> {
                int id = newIncident(service);
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(id, CREATOR, "No asignado"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(id, OUTSIDER, "Ajeno"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(id, 4, "Inactivo"));
            }
            case "requestPendingReply" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Primera pregunta");
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE,
                                "Segunda pregunta no permitida aun"));
            }
            case "requestClosed" -> {
                int id = newIncident(service);
                service.closeIncident(id, ASSIGNEE, "Resuelta");
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "Demasiado tarde"));
            }
            case "requestNonexistentIncident" -> {
                assertThrows(IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(99999, ASSIGNEE, "Pregunta"));
                assertEquals(0, count(db, "incident_comment"));
                assertEquals(0, count(db, "incident_history"));
            }
            case "requestFromOpen" -> {
                int id = newIncident(service);
                update(db, "UPDATE incident SET status='OPEN' WHERE id=?", id);
                assertRejectedUnchanged(db, id, IllegalStateException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "Pregunta"));
            }
            case "creatorResponds" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Donde esta la fuga?");
                service.addComment(id, CREATOR, "En el vestuario masculino");
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(ORIGINAL, description(db, id));
                assertEquals(2, comments(db, id).size());
                assertComment(comments(db, id).get(0), ASSIGNEE, "Donde esta la fuga?");
                assertComment(comments(db, id).get(1), CREATOR,
                        "En el vestuario masculino");
                assertEquals(4, history(db, id).size());
                assertChange(last(history(db, id)), CREATOR, "STATUS",
                        "PENDING_REPLY", "ASSIGNED");
                assertEquals(2, service.findIncidentComments(id, ASSIGNEE).size());
                assertEquals(2, service.findIncidentComments(id, CREATOR).size());
            }
            case "responseOnlyByCreator" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.addComment(id, ASSIGNEE, "No soy el creador"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.addComment(id, OUTSIDER, "No participo"));
                assertRejectedUnchanged(db, id, IllegalArgumentException.class,
                        () -> service.addComment(99999, CREATOR, "No existe"));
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
            case "commentWhileAssigned" -> {
                int id = newIncident(service);
                service.addComment(id, CREATOR, "Informacion adicional espontanea");
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(2, history(db, id).size());
                assertEquals(1, comments(db, id).size());
                assertComment(comments(db, id).get(0), CREATOR,
                        "Informacion adicional espontanea");
            }
            case "multipleRequestReplyCycles" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta 1");
                service.addComment(id, CREATOR, "Respuesta 1");
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta 2");
                service.addComment(id, CREATOR, "Respuesta 2");
                service.closeIncident(id, ASSIGNEE, "Resuelto finalmente");
                assertEquals("CLOSED", status(db, id));
                assertEquals(5, comments(db, id).size());
                assertEquals(7, history(db, id).size());
                assertEquals(List.of("Pregunta 1", "Respuesta 1", "Pregunta 2",
                                "Respuesta 2", "Resuelto finalmente"),
                        comments(db, id).stream().map(row -> (String) row[3]).toList());
                assertEquals(List.of("ASSIGNED", "PENDING_REPLY", "ASSIGNED",
                                "PENDING_REPLY", "ASSIGNED", "CLOSED"),
                        history(db, id).stream().filter(r -> "STATUS".equals(r[1]))
                                .map(r -> (String) r[3]).toList());
            }
            case "descriptionNeverChanges" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                assertEquals(ORIGINAL, description(db, id));
                service.addComment(id, CREATOR, "Respuesta");
                assertEquals(ORIGINAL, description(db, id));
                service.closeIncident(id, ASSIGNEE, "Resolucion");
                assertEquals(ORIGINAL, description(db, id));
            }
            case "initialAssignmentHistory" -> {
                int id = newIncident(service);
                assertEquals(ASSIGNEE, assignee(db, id));
                List<Object[]> changes = history(db, id);
                assertEquals(2, changes.size());
                assertChange(changes.get(0), null, "ASSIGNMENT", null,
                        String.valueOf(ASSIGNEE));
                assertChange(changes.get(1), null, "STATUS", "OPEN", "ASSIGNED");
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
            case "historyAndCommentsTimestamps" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                service.addComment(id, CREATOR, "Respuesta");
                service.closeIncident(id, ASSIGNEE, "Resolucion");
                for (Object[] row : history(db, id)) {
                    assertNotNull(row[6], "Toda transicion debe guardar fecha");
                }
                for (Object[] row : comments(db, id)) {
                    assertNotNull(row[4], "Todo comentario debe guardar fecha");
                }
                checkChronological(history(db, id), 6);
                checkChronological(comments(db, id), 4);
            }
            case "listAssignedIncidents" -> {
                int first = newIncident(service); // asignado a Ana
                int second = service.createIncident(CREATOR, 2,
                        IncidentType.PLATFORM, "Incidencia de Bruno");
                assertEquals(ASSIGNEE, assignee(db, first));
                assertEquals(CREATOR, assignee(db, second));
                List<IncidentDto> ana = service.findIncidentsAssignedTo(ASSIGNEE);
                List<IncidentDto> bruno = service.findIncidentsAssignedTo(CREATOR);
                assertEquals(1, ana.size());
                assertEquals(first, ana.get(0).id());
                assertEquals("ASSIGNED", ana.get(0).status());
                assertEquals(1, bruno.size());
                assertEquals(second, bruno.get(0).id());
                assertEquals("Bruno", ana.get(0).employeeName());
                service.closeIncident(first, ASSIGNEE, "Arreglada");
                assertEquals("CLOSED",
                        service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
            }
            case "listAssignedInvalidEmployee" -> {
                for (int employee : new int[]{0, -1, 4, 99999}) {
                    assertThrows(IllegalArgumentException.class,
                            () -> service.findIncidentsAssignedTo(employee));
                }
                assertTrue(service.findIncidentsAssignedTo(ASSIGNEE).isEmpty());
            }
            case "twoIncidentsAreIndependent" -> {
                int first = newIncident(service);
                int second = service.createIncident(CREATOR, 2,
                        IncidentType.PLATFORM, "Otro problema");
                service.requestIncidentDetails(first, ASSIGNEE, "Pregunta primera");
                assertEquals("PENDING_REPLY", status(db, first));
                assertEquals("ASSIGNED", status(db, second));
                assertEquals(1, comments(db, first).size());
                assertEquals(0, comments(db, second).size());
                assertEquals(3, history(db, first).size());
                assertEquals(2, history(db, second).size());
            }
            case "rollbackCloseOnCommentFailure" -> {
                int id = newIncident(service);
                update(db, "ALTER TABLE incident_comment ADD CONSTRAINT hu_no_resolution "
                        + "CHECK (content <> 'BLOQUEADO')");
                assertThrows(RuntimeException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "BLOQUEADO"));
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(0, comments(db, id).size());
                assertEquals(2, history(db, id).size());
            }
            case "rollbackCloseOnHistoryFailure" -> {
                int id = newIncident(service);
                update(db, "ALTER TABLE incident_history ADD CONSTRAINT hu_no_closed "
                        + "CHECK (new_value <> 'CLOSED')");
                assertThrows(RuntimeException.class,
                        () -> service.closeIncident(id, ASSIGNEE, "Reparada"));
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(0, comments(db, id).size());
                assertEquals(2, history(db, id).size());
            }
            case "rollbackRequestOnCommentFailure" -> {
                int id = newIncident(service);
                update(db, "ALTER TABLE incident_comment ADD CONSTRAINT hu_no_question "
                        + "CHECK (content <> 'BLOQUEADO')");
                assertThrows(RuntimeException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "BLOQUEADO"));
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(0, comments(db, id).size());
                assertEquals(2, history(db, id).size());
            }
            case "rollbackRequestOnHistoryFailure" -> {
                int id = newIncident(service);
                update(db, "ALTER TABLE incident_history ADD CONSTRAINT hu_no_pending "
                        + "CHECK (new_value <> 'PENDING_REPLY')");
                assertThrows(RuntimeException.class,
                        () -> service.requestIncidentDetails(id, ASSIGNEE, "Pregunta"));
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(0, comments(db, id).size());
                assertEquals(2, history(db, id).size());
            }

            // FALLO EN EL HISTORICO AL RESPONDER: SE REVIERTEN COMENTARIO Y ESTADO
            case "commentRollbackOnHistoryFailure" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Primera pregunta");
                update(db, "ALTER TABLE incident_history ADD CONSTRAINT hu_no_reply "
                        + "CHECK (NOT (change_type='STATUS' "
                        + "AND previous_value='PENDING_REPLY' AND new_value='ASSIGNED'))");
                assertThrows(RuntimeException.class,
                        () -> service.addComment(id, CREATOR, "Respuesta fallida"));
                assertEquals("PENDING_REPLY", status(db, id));
                assertEquals(ORIGINAL, description(db, id));
                assertEquals(1, comments(db, id).size());
                assertEquals(3, history(db, id).size());
            }

            // DTO DE LA LISTA DE ASIGNACIONES Y SU AUTOR REAL
            case "assignedDtoFields" -> {
                int id = newIncident(service);
                List<IncidentDto> rows = service.findIncidentsAssignedTo(ASSIGNEE);
                assertEquals(1, rows.size());
                IncidentDto row = rows.get(0);
                assertEquals(id, row.id());
                assertEquals("Pool", row.facilityName());
                assertEquals("OTHER", row.type());
                assertEquals("ASSIGNED", row.status());
                assertEquals(ORIGINAL, row.description());
                assertEquals("Bruno", row.employeeName());
                assertNotNull(row.createdAt());
            }

            // COMENTARIOS Y CAMBIOS DEVUELVEN NOMBRES, AUTORES Y FECHAS
            case "authorNamesAndTimestampsDto" -> {
                int id = newIncident(service);
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                service.addComment(id, CREATOR, "Respuesta");
                var commentsDto = service.findIncidentComments(id, CREATOR);
                assertEquals(2, commentsDto.size());
                assertEquals("Ana", commentsDto.get(0).authorName());
                assertEquals("Bruno", commentsDto.get(1).authorName());
                assertEquals(ASSIGNEE, commentsDto.get(0).authorId());
                assertEquals(CREATOR, commentsDto.get(1).authorId());
                assertNotNull(commentsDto.get(0).createdAt());
                assertNotNull(commentsDto.get(1).createdAt());
                var historyDto = service.findIncidentHistory(id, ASSIGNEE);
                assertEquals(4, historyDto.size());
                assertNull(historyDto.get(0).authorId());
                assertNull(historyDto.get(0).authorName());
                assertEquals("Ana", historyDto.get(2).authorName());
                assertEquals("Bruno", historyDto.get(3).authorName());
                assertEquals("PENDING_REPLY", historyDto.get(3).previousValue());
                assertEquals("ASSIGNED", historyDto.get(3).newValue());
            }

            // LA LISTA DE ASIGNADAS REFLEJA LOS CAMBIOS DE ESTADO
            case "assignedListReflectsChanges" -> {
                int id = newIncident(service);
                assertEquals("ASSIGNED", service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
                service.requestIncidentDetails(id, ASSIGNEE, "Pregunta");
                assertEquals("PENDING_REPLY", service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
                service.addComment(id, CREATOR, "Respuesta");
                assertEquals("ASSIGNED", service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
                service.closeIncident(id, ASSIGNEE, "Resuelta");
                assertEquals("CLOSED", service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
            }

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
            case "closedIncidentRemainsInAssigneeList" -> {
                int id = newIncident(service);
                service.closeIncident(id, ASSIGNEE, "Terminado");
                assertEquals(1, service.findIncidentsAssignedTo(ASSIGNEE).size());
                assertEquals("CLOSED", service.findIncidentsAssignedTo(ASSIGNEE).get(0).status());
                assertEquals(3, service.findIncidentHistory(id, ASSIGNEE).size());
                assertEquals(1, service.findIncidentComments(id, ASSIGNEE).size());
            }

            // EL COMENTARIO LIBRE CONSERVA SU TEXTO SIN MODIFICAR LA DESCRIPCION
            case "commentContentPreserved" -> {
                int id = newIncident(service);
                service.addComment(id, CREATOR, "  Detalles adicionales  ");
                assertEquals("  Detalles adicionales  ", comments(db, id).get(0)[3]);
                assertEquals(ORIGINAL, description(db, id));
                assertEquals("ASSIGNED", status(db, id));
                assertEquals(2, history(db, id).size());
            }

            // SOLICITAR DETALLES NO MODIFICA DESCRIPCION NI COMENTARIOS ANTERIORES
            case "requestPreservesOriginalCommentAndDescription" -> {
                int id = newIncident(service);
                service.addComment(id, CREATOR, "Contexto previo");
                service.requestIncidentDetails(id, ASSIGNEE, "Donde sucede?");
                assertEquals(ORIGINAL, description(db, id));
                assertEquals(List.of("Contexto previo", "Donde sucede?"),
                        comments(db, id).stream().map(row -> (String) row[3]).toList());
                assertEquals(3, history(db, id).size());
                assertEquals("PENDING_REPLY", status(db, id));
            }

            // CERRAR DEBE AÑADIR SU RESOLUCION SIN BORRAR LA CONVERSACION
            case "closePreservesPreviousComments" -> {
                int id = newIncident(service);
                service.addComment(id, CREATOR, "Contexto");
                service.closeIncident(id, ASSIGNEE, "Reparacion completada");
                assertEquals(List.of("Contexto", "Reparacion completada"),
                        comments(db, id).stream().map(row -> (String) row[3]).toList());
                assertEquals(ORIGINAL, description(db, id));
                assertEquals("CLOSED", status(db, id));
            }

            // CADA ASIGNADO SOLO GESTIONA SUS PROPIAS INCIDENCIAS
            case "twoAssigneesCannotActOnEachOthersCases" -> {
                int first = newIncident(service);
                int second = service.createIncident(CREATOR, 2, IncidentType.PLATFORM, "Segunda");
                assertEquals(ASSIGNEE, assignee(db, first));
                assertEquals(CREATOR, assignee(db, second));
                assertRejectedUnchanged(db, first, IllegalArgumentException.class,
                        () -> service.closeIncident(first, CREATOR, "No es mia"));
                assertRejectedUnchanged(db, second, IllegalArgumentException.class,
                        () -> service.requestIncidentDetails(second, ASSIGNEE, "No es mia"));
                service.closeIncident(first, ASSIGNEE, "Resuelta");
                service.requestIncidentDetails(second, CREATOR, "Pregunta valida");
                assertEquals("CLOSED", status(db, first));
                assertEquals("PENDING_REPLY", status(db, second));
            }

            // LECTURAS RECHAZADAS NUNCA DEBEN MODIFICAR EL ESTADO DE LA BD
            case "invalidReadDoesNotChangeDatabase" -> {
                int id = newIncident(service);
                int oldIncidents = count(db, "incident");
                int oldComments = count(db, "incident_comment");
                int oldHistory = count(db, "incident_history");
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentComments(id, OUTSIDER));
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentHistory(id, OUTSIDER));
                assertThrows(IllegalArgumentException.class,
                        () -> service.findIncidentsAssignedTo(4));
                assertEquals(oldIncidents, count(db, "incident"));
                assertEquals(oldComments, count(db, "incident_comment"));
                assertEquals(oldHistory, count(db, "incident_history"));
                assertEquals(ORIGINAL, description(db, id));
                assertEquals("ASSIGNED", status(db, id));
            }

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + args[0]);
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
