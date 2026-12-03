package ips.clubmanagement.incident;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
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
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración de la HU 34904.
 * Cada escenario se ejecuta en otro proceso para aislar la BD H2.
 * Las pruebas verifican las reglas de negocio.
 */
public class TestHU34904 {

    @TempDir
    Path directory;

    @ParameterizedTest(name = "HU34904 - {0}")
    @ValueSource(strings = {
            "createAndHistory",
            "leastBusy",
            "differentTeam",
            "withoutSchedule",
            "singleEligibleSchedule",
            "noEligibleEmployee",
            "duplicateSameDay",
            "duplicateAcrossCreators",
            "differentTypeAndFacility",
            "closedAndPreviousDay",
            "validations",
            "allIncidentTypes",
            "ownIncidents",
            "commentsAndStatus",
            "commentWhileAssigned",
            "commentPermissions",
            "facilities",
            "duplicateThreeReports",
            "duplicateWhilePendingReply",
            "duplicateDifferentTimeSameDay",
            "reopenAfterRealClose",
            "previousDayNotDuplicated",
            "leastBusyCountsPendingReply",
            "leastBusyIgnoresClosed",
            "inactiveAssigneeExcluded",
            "otherTeamAssignee",
            "adminNeverAssigned",
            "employeeWithoutTeamExcluded",
            "expiredScheduleExcluded",
            "scheduleWithNoWorkingDaysExcluded",
            "createdIncidentDtoFields",
            "commentsDtoAndOrder",
            "historyDtoAndOrder",
            "rollbackCreateOnHistoryFailure",
            "rollbackDuplicateOnCommentFailure"
    })
    void hu34904(String scenario) throws Exception {

        Path resources = directory.resolve("src/main/resources");

        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.createDirectories(resources.resolve("queries"));

        Files.writeString(
                resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url=jdbc:h2:mem:hu34904;"
                        + "MODE=MySQL;DB_CLOSE_DELAY=-1\n"
        );

        Files.copy(
                Path.of("src/main/resources/sqlScripts/reset.sql"),
                resources.resolve("sqlScripts/reset.sql")
        );
        Files.copy(
                Path.of("src/main/resources/sqlScripts/triggers.sql"),
                resources.resolve("sqlScripts/triggers.sql")
        );

        try (var files = Files.list(
                Path.of("src/main/resources/queries"))) {

            for (Path source : files
                    .filter(p -> p.toString().endsWith(".properties"))
                    .toList()) {

                Files.copy(
                        source,
                        resources.resolve("queries")
                                .resolve(source.getFileName())
                );
            }
        }

        Path output = directory.resolve("output.txt");

        String javaExecutable = Path.of(
                System.getProperty("java.home"),
                "bin",
                "java"
        ).toString();

        String cp = System.getProperty(
                "surefire.test.class.path",
                System.getProperty("java.class.path")
        );

        String absoluteClasspath = java.util.Arrays.stream(
                        cp.split(java.io.File.pathSeparator)
                )
                .map(p -> Path.of(p).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(
                        java.io.File.pathSeparator
                ));

        Process process = new ProcessBuilder(
                javaExecutable,
                "-Djava.awt.headless=true",
                "-cp",
                absoluteClasspath,
                TestHU34904.class.getName(),
                scenario
        )
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(output.toFile())
                .start();

        try {
            boolean finished = process.waitFor(
                    30,
                    TimeUnit.SECONDS
            );

            assertTrue(
                    finished,
                    "Timeout en " + scenario + ":\n"
                            + Files.readString(output)
            );

            assertEquals(
                    0,
                    process.exitValue(),
                    "Error en " + scenario + ":\n"
                            + Files.readString(output)
            );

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

            // CREACIÓN E HISTORIAL
            case "createAndHistory" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Fuga de agua"
                );

                assertTrue(id > 0);

                Object[] incident = single(
                        db,
                        "SELECT creator_id,facility_id,assignee_id,"
                                + "type,status,description,created_at "
                                + "FROM incident WHERE id=?",
                        id
                );

                assertEquals(2, number(incident[0]));
                assertEquals(1, number(incident[1]));
                assertEquals(2, number(incident[2]));
                assertEquals("FACILITIES", incident[3]);
                assertEquals("ASSIGNED", incident[4]);
                assertEquals("Fuga de agua", incident[5]);
                assertNotNull(incident[6]);

                assertEquals(2, count(db, "incident_history"));

                List<Object[]> history = query(
                        db,
                        "SELECT change_type,previous_value,new_value "
                                + "FROM incident_history "
                                + "WHERE incident_id=? ORDER BY id",
                        id
                );

                assertEquals("ASSIGNMENT", history.get(0)[0]);
                assertEquals("2", history.get(0)[2]);

                assertEquals("STATUS", history.get(1)[0]);
                assertEquals("OPEN", history.get(1)[1]);
                assertEquals("ASSIGNED", history.get(1)[2]);
            }

            // EMPLEADO CON MENOS INCIDENCIAS
            case "leastBusy" -> {

                int first = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Fuga"
                );

                int second = service.createIncident(
                        2,
                        2,
                        IncidentType.FACILITIES,
                        "Máquina averiada"
                );

                assertEquals(2, assignee(db, first));
                assertEquals(3, assignee(db, second));
            }

            // EMPLEADOS DE OTRO EQUIPO
            case "differentTeam" -> {

                update(
                        db,
                        "UPDATE employee SET is_active=false "
                                + "WHERE id IN (2,3)"
                );

                assertThrows(
                        IllegalStateException.class,
                        () -> service.createIncident(
                                1,
                                1,
                                IncidentType.OTHER,
                                "Sin equipo disponible"
                        )
                );

                assertEquals(0, count(db, "incident"));
            }

            // EMPLEADOS SIN JORNADA
            case "withoutSchedule" -> {

                update(
                        db,
                        "DELETE FROM schedule "
                                + "WHERE employee_id IN (2,3)"
                );

                assertThrows(
                        IllegalStateException.class,
                        () -> service.createIncident(
                                1,
                                1,
                                IncidentType.OTHER,
                                "Sin turnos"
                        )
                );

                assertEquals(0, count(db, "incident"));
            }

            // UNICO EMPLEADO CON TURNO VALIDO
            case "singleEligibleSchedule" -> {

                update(
                        db,
                        "DELETE FROM schedule "
                                + "WHERE employee_id IN (2,3)"
                );

                update(
                        db,
                        "UPDATE employee SET is_active=false "
                                + "WHERE id=3"
                );

                insertSchedule(db, 2, "'08:00:00'");

                int id = service.createIncident(
                        1,
                        1,
                        IncidentType.OTHER,
                        "Turno valido"
                );

                assertEquals(2, assignee(db, id));
            }

            // SIN EMPLEADOS DISPONIBLES
            case "noEligibleEmployee" -> {

                update(
                        db,
                        "UPDATE employee SET is_active=false "
                                + "WHERE role='EMPLOYEE'"
                );

                assertThrows(
                        IllegalStateException.class,
                        () -> service.createIncident(
                                1,
                                1,
                                IncidentType.OTHER,
                                "Sin candidatos"
                        )
                );

                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_history"));
            }

            // INCIDENCIA DUPLICADA EL MISMO DÍA
            case "duplicateSameDay" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Primera descripción"
                );

                int duplicate = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Información adicional"
                );

                assertEquals(id, duplicate);
                assertEquals(1, count(db, "incident"));

                Object[] comment = single(
                        db,
                        "SELECT author_id,content "
                                + "FROM incident_comment "
                                + "WHERE incident_id=?",
                        id
                );

                assertEquals(2, number(comment[0]));
                assertEquals("Información adicional", comment[1]);

                assertEquals(2, count(db, "incident_history"));
            }

            // DUPLICADO DE OTRO EMPLEADO
            case "duplicateAcrossCreators" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Primera"
                );

                int duplicate = service.createIncident(
                        3,
                        1,
                        IncidentType.FACILITIES,
                        "Segundo aviso"
                );

                assertEquals(id, duplicate);
                assertEquals(1, count(db, "incident"));

                assertEquals(
                        3,
                        number(single(
                                db,
                                "SELECT author_id "
                                        + "FROM incident_comment "
                                        + "WHERE incident_id=?",
                                id
                        )[0])
                );

                assertEquals(
                        2,
                        number(single(
                                db,
                                "SELECT creator_id "
                                        + "FROM incident WHERE id=?",
                                id
                        )[0])
                );
            }

            // DIFERENTES TIPOS E INSTALACIONES
            case "differentTypeAndFacility" -> {

                int a = service.createIncident(
                        2, 1, IncidentType.FACILITIES, "A"
                );

                int b = service.createIncident(
                        2, 1, IncidentType.PLATFORM, "B"
                );

                int c = service.createIncident(
                        2, 2, IncidentType.FACILITIES, "C"
                );

                assertNotEquals(a, b);
                assertNotEquals(a, c);
                assertNotEquals(b, c);

                assertEquals(3, count(db, "incident"));
            }

            // INCIDENCIAS CERRADAS Y DE DÍAS ANTERIORES
            case "closedAndPreviousDay" -> {

                int closed = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Cerrada"
                );

                update(
                        db,
                        "UPDATE incident SET status='CLOSED' "
                                + "WHERE id=?",
                        closed
                );

                int yesterday = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Ayer"
                );

                assertNotEquals(closed, yesterday);

                update(
                        db,
                        "UPDATE incident "
                                + "SET created_at=DATEADD("
                                + "'DAY',-1,CURRENT_DATE) "
                                + "WHERE id=?",
                        yesterday
                );

                int today = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Hoy"
                );

                assertNotEquals(yesterday, today);
                assertEquals(3, count(db, "incident"));
            }

            // VALIDACIONES
            case "validations" -> {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                0, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                99, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                4, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 0, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 99, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, null, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, IncidentType.OTHER, null
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, IncidentType.OTHER, " \n "
                        )
                );

                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_comment"));
                assertEquals(0, count(db, "incident_history"));
            }

            // CUATRO TIPOS DE INCIDENCIA
            case "allIncidentTypes" -> {

                IncidentType[] types = IncidentType.values();

                assertEquals(4, types.length);

                for (IncidentType type : types) {

                    int id = service.createIncident(
                            2,
                            1,
                            type,
                            "Incidencia " + type
                    );

                    assertEquals(
                            type.name(),
                            single(
                                    db,
                                    "SELECT type FROM incident WHERE id=?",
                                    id
                            )[0]
                    );
                }

                assertEquals(4, count(db, "incident"));
            }

            // CONSULTAR INCIDENCIAS PROPIAS
            case "ownIncidents" -> {

                int ana = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Ana"
                );

                int bruno = service.createIncident(
                        3,
                        2,
                        IncidentType.PLATFORM,
                        "Bruno"
                );

                List<IncidentDto> mine =
                        service.findIncidentsCreatedBy(2);

                assertEquals(1, mine.size());
                assertEquals(ana, mine.get(0).id());

                List<IncidentDto> his =
                        service.findIncidentsCreatedBy(3);

                assertEquals(1, his.size());
                assertEquals(bruno, his.get(0).id());

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.findIncidentsCreatedBy(4)
                );
            }

            // COMENTARIOS Y CAMBIO DE ESTADO
            case "commentsAndStatus" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.OTHER,
                        "Incidencia"
                );

                update(
                        db,
                        "UPDATE incident "
                                + "SET status='PENDING_REPLY' "
                                + "WHERE id=?",
                        id
                );

                service.addComment(
                        id,
                        2,
                        "Respuesta del creador"
                );

                assertEquals("ASSIGNED", status(db, id));
                assertEquals(1, count(db, "incident_comment"));
                assertEquals(3, count(db, "incident_history"));

                Object[] row = single(
                        db,
                        "SELECT author_id,change_type,"
                                + "previous_value,new_value "
                                + "FROM incident_history "
                                + "WHERE incident_id=? "
                                + "ORDER BY id DESC LIMIT 1",
                        id
                );

                assertEquals(2, number(row[0]));
                assertEquals("STATUS", row[1]);
                assertEquals("PENDING_REPLY", row[2]);
                assertEquals("ASSIGNED", row[3]);
            }

            // COMENTARIO SIN CAMBIO DE ESTADO
            case "commentWhileAssigned" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.OTHER,
                        "Incidencia"
                );

                service.addComment(
                        id,
                        2,
                        "Dato añadido"
                );

                assertEquals("ASSIGNED", status(db, id));
                assertEquals(1, count(db, "incident_comment"));
                assertEquals(2, count(db, "incident_history"));
            }

            // PERMISOS Y VALIDACIONES DE COMENTARIOS
            case "commentPermissions" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.OTHER,
                        "Incidencia"
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                id,
                                3,
                                "No soy el creador"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                id,
                                2,
                                "  "
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                id,
                                2,
                                null
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                9999,
                                2,
                                "Inexistente"
                        )
                );

                assertEquals(0, count(db, "incident_comment"));
                assertEquals(2, count(db, "incident_history"));
            }

            // CONSULTAR INSTALACIONES
            case "facilities" -> {

                List<Facility> facilities =
                        service.findAllFacilities();

                assertEquals(2, facilities.size());

                assertEquals(
                        List.of("Gym", "Pool"),
                        facilities.stream()
                                .map(Facility::getName)
                                .toList()
                );

                assertEquals(2, facilities.get(0).getId());

                assertEquals(
                        FacilityType.GYM,
                        facilities.get(0).getType()
                );
            }


            // VARIOS AVISOS EQUIVALENTES SOLO CREAN UNA INCIDENCIA
            case "duplicateThreeReports" -> {
                int id = service.createIncident(2, 1, IncidentType.FACILITIES, "Original");
                int assignedBefore = assignee(db, id);
                assertEquals(id, service.createIncident(3, 1, IncidentType.FACILITIES, "Segundo aviso"));
                assertEquals(id, service.createIncident(2, 1, IncidentType.FACILITIES, "Tercer aviso"));
                assertEquals(1, count(db, "incident"));
                assertEquals(2, count(db, "incident_comment"));
                assertEquals(2, count(db, "incident_history"));
                assertEquals(assignedBefore, assignee(db, id));
                assertEquals("Original", single(db,
                        "SELECT description FROM incident WHERE id=?", id)[0]);
                List<Object[]> comments = query(db,
                        "SELECT author_id,content FROM incident_comment WHERE incident_id=? ORDER BY id", id);
                assertEquals(3, number(comments.get(0)[0]));
                assertEquals("Segundo aviso", comments.get(0)[1]);
                assertEquals(2, number(comments.get(1)[0]));
                assertEquals("Tercer aviso", comments.get(1)[1]);
            }

            // UNA INCIDENCIA PENDIENTE DE RESPUESTA SIGUE CONSIDERANDOSE ABIERTA
            case "duplicateWhilePendingReply" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Original");
                update(db, "UPDATE incident SET status='PENDING_REPLY' WHERE id=?", id);
                assertEquals(id, service.createIncident(3, 1, IncidentType.OTHER, "Nuevo aviso"));
                assertEquals("PENDING_REPLY", status(db, id));
                assertEquals(1, count(db, "incident"));
                assertEquals(1, count(db, "incident_comment"));
                assertEquals(2, count(db, "incident_history"));
            }

            // EL DUPLICADO SE CALCULA POR DIA NATURAL Y NO POR HORA
            case "duplicateDifferentTimeSameDay" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Aviso de hoy");
                update(db, "UPDATE incident SET created_at=CURRENT_DATE WHERE id=?", id);
                assertEquals(id, service.createIncident(3, 1, IncidentType.OTHER, "Otro momento"));
                assertEquals(1, count(db, "incident"));
            }

            // DESPUES DE CERRAR SE ADMITE OTRA INCIDENCIA DEL MISMO TIPO
            case "reopenAfterRealClose" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Primera");
                service.closeIncident(id, assignee(db, id), "Resuelta");
                int next = service.createIncident(2, 1, IncidentType.OTHER, "Nueva averia");
                assertNotEquals(id, next);
                assertEquals("CLOSED", status(db, id));
                assertEquals("ASSIGNED", status(db, next));
                assertEquals(2, count(db, "incident"));
                assertEquals(1, count(db, "incident_comment"));
                assertEquals(5, count(db, "incident_history"));
            }

            // MISMA INSTALACION Y TIPO EN DISTINTO DIA NATURAL
            case "previousDayNotDuplicated" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Ayer");
                update(db, "UPDATE incident SET created_at=DATEADD('SECOND',-1,CURRENT_DATE) WHERE id=?", id);
                int today = service.createIncident(3, 1, IncidentType.OTHER, "Hoy");
                assertNotEquals(id, today);
                assertEquals(2, count(db, "incident"));
                assertEquals(0, count(db, "incident_comment"));
            }

            // PENDING_REPLY CUENTA COMO INCIDENCIA PENDIENTE PARA EL REPARTO
            case "leastBusyCountsPendingReply" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Primera");
                assertEquals(2, assignee(db, id));
                service.requestIncidentDetails(id, 2, "Necesito mas datos");
                int next = service.createIncident(2, 2, IncidentType.OTHER, "Segunda");
                assertEquals(3, assignee(db, next));
            }

            // LAS INCIDENCIAS CERRADAS NO DEBEN PENALIZAR EL REPARTO
            case "leastBusyIgnoresClosed" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Primera");
                service.closeIncident(id, 2, "Resuelta");
                int next = service.createIncident(2, 2, IncidentType.OTHER, "Segunda");
                assertEquals(2, assignee(db, next));
            }

            // UN TRABAJADOR INACTIVO NO ES CANDIDATO
            case "inactiveAssigneeExcluded" -> {
                update(db, "UPDATE employee SET is_active=FALSE WHERE id=2");
                int id = service.createIncident(1, 1, IncidentType.OTHER, "Mantenimiento");
                assertEquals(3, assignee(db, id));
            }

            // EL CANDIDATO DEBE PERTENECER AL EQUIPO DE LA INSTALACION
            case "otherTeamAssignee" -> {
                update(db, "INSERT INTO facility(id,name,type,team_id) VALUES (3,'Pista','TENNIS_COURT',2)");
                int id = service.createIncident(1, 3, IncidentType.FACILITIES, "Pista rota");
                assertEquals(5, assignee(db, id));
            }

            // EL ADMINISTRADOR NO PUEDE SER ASIGNADO, AUNQUE TENGA TURNO
            case "adminNeverAssigned" -> {
                insertSchedule(db, 1, "'08:00:00'");
                update(db, "UPDATE employee SET is_active=FALSE WHERE id IN (2,3)");
                assertThrows(IllegalStateException.class,
                        () -> service.createIncident(1, 1, IncidentType.OTHER, "Sin empleados"));
                assertEquals(0, count(db, "incident"));
            }

            // EL EMPLEADO SIN EQUIPO NO CONSERVA LA ASIGNACION A LA INSTALACION
            case "employeeWithoutTeamExcluded" -> {
                update(db, "UPDATE employee SET team_id=NULL WHERE id=2");
                int id = service.createIncident(1, 1, IncidentType.OTHER, "Sin equipo");
                assertEquals(3, assignee(db, id));
            }

            // NO SE PUEDE ASIGNAR AL EMPLEADO SI SU JORNADA YA EXPIRO
            case "expiredScheduleExcluded" -> {
                update(db, "UPDATE schedule SET start_date=DATEADD('DAY',-30,CURRENT_DATE),"
                        + " end_date=DATEADD('DAY',-2,CURRENT_DATE) WHERE employee_id=2");
                int id = service.createIncident(1, 1, IncidentType.OTHER, "Turno expirado");
                assertEquals(3, assignee(db, id));
            }

            // UNA JORNADA SIN HORAS DE TRABAJO NO ES ELEGIBLE
            case "scheduleWithNoWorkingDaysExcluded" -> {
                update(db, "UPDATE schedule SET monday_start=NULL,tuesday_start=NULL,"
                        + "wednesday_start=NULL,thursday_start=NULL,friday_start=NULL,"
                        + "saturday_start=NULL,sunday_start=NULL WHERE employee_id=2");
                int id = service.createIncident(1, 1, IncidentType.OTHER, "No trabaja");
                assertEquals(3, assignee(db, id));
            }

            // DTO DE CONSULTA: ID, INSTALACION, ESTADO, DESCRIPCION Y ASIGNADO
            case "createdIncidentDtoFields" -> {
                int id = service.createIncident(2, 1, IncidentType.PLATFORM, "Problema plataforma");
                List<IncidentDto> rows = service.findIncidentsCreatedBy(2);
                assertEquals(1, rows.size());
                IncidentDto dto = rows.get(0);
                assertEquals(id, dto.id());
                assertEquals("Pool", dto.facilityName());
                assertEquals("PLATFORM", dto.type());
                assertEquals("ASSIGNED", dto.status());
                assertEquals("Problema plataforma", dto.description());
                assertEquals("Ana", dto.employeeName());
                assertNotNull(dto.createdAt());
            }

            // COMENTARIOS: CAMPOS DEL DTO, AUTORIA Y ORDEN DE INSERCION
            case "commentsDtoAndOrder" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Original");
                service.addComment(id, 2, "Primera nota");
                service.addComment(id, 2, "Segunda nota");
                List<IncidentCommentDto> rows = service.findIncidentComments(id, 2);
                assertEquals(2, rows.size());
                assertEquals("Primera nota", rows.get(0).content());
                assertEquals("Segunda nota", rows.get(1).content());
                for (IncidentCommentDto row : rows) {
                    assertEquals(2, row.authorId());
                    assertEquals("Ana", row.authorName());
                    assertNotNull(row.createdAt());
                    assertNotNull(row.id());
                }
                assertEquals("Original", single(db,
                        "SELECT description FROM incident WHERE id=?", id)[0]);
            }

            // HISTORICO: CAMPOS DTO, ORDEN Y AUTORIA AUTOMATICA
            case "historyDtoAndOrder" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Original");
                List<IncidentHistoryDto> rows = service.findIncidentHistory(id, 2);
                assertEquals(2, rows.size());
                assertEquals("ASSIGNMENT", rows.get(0).changeType());
                assertNull(rows.get(0).authorId());
                assertNull(rows.get(0).authorName());
                assertEquals(String.valueOf(assignee(db, id)), rows.get(0).newValue());
                assertEquals("STATUS", rows.get(1).changeType());
                assertEquals("OPEN", rows.get(1).previousValue());
                assertEquals("ASSIGNED", rows.get(1).newValue());
                assertNotNull(rows.get(0).createdAt());
                assertNotNull(rows.get(1).createdAt());
            }

            // SI FALLA EL HISTORICO, NO QUEDA INCIDENCIA NI ASIGNACION A MEDIAS
            case "rollbackCreateOnHistoryFailure" -> {
                update(db, "ALTER TABLE incident_history ADD CONSTRAINT hu_no_assignment "
                        + "CHECK (change_type <> 'ASSIGNMENT')");
                assertThrows(RuntimeException.class,
                        () -> service.createIncident(2, 1, IncidentType.OTHER, "Prueba rollback"));
                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_history"));
                assertEquals(0, count(db, "incident_comment"));
            }

            // SI FALLA UN AVISO DUPLICADO, NO SE DUPLICA NI CAMBIA LA INCIDENCIA
            case "rollbackDuplicateOnCommentFailure" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Original");
                update(db, "ALTER TABLE incident_comment ADD CONSTRAINT hu_no_duplicate "
                        + "CHECK (content <> 'BLOQUEADO')");
                assertThrows(RuntimeException.class,
                        () -> service.createIncident(3, 1, IncidentType.OTHER, "BLOQUEADO"));
                assertEquals(1, count(db, "incident"));
                assertEquals(0, count(db, "incident_comment"));
                assertEquals(2, count(db, "incident_history"));
                assertEquals("Original", single(db,
                        "SELECT description FROM incident WHERE id=?", id)[0]);
            }

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + args[0]
            );
        }
    }

    // DATOS INICIALES

    private static void seed(AppDatabase db) throws SQLException {

        update(
                db,
                "INSERT INTO team(id,name) VALUES "
                        + "(1,'Equipo 1'),(2,'Equipo 2')"
        );

        update(
                db,
                "INSERT INTO employee("
                        + "id,name,role,is_active,team_id) VALUES "
                        + "(1,'Admin','ADMIN',TRUE,1),"
                        + "(2,'Ana','EMPLOYEE',TRUE,1),"
                        + "(3,'Bruno','EMPLOYEE',TRUE,1),"
                        + "(4,'Inactivo','EMPLOYEE',FALSE,1),"
                        + "(5,'Otro equipo','EMPLOYEE',TRUE,2)"
        );

        update(
                db,
                "INSERT INTO facility("
                        + "id,name,type,team_id) VALUES "
                        + "(1,'Pool','POOL',1),"
                        + "(2,'Gym','GYM',1)"
        );

        insertSchedule(db, 2, "'08:00:00'");
        insertSchedule(db, 3, "'08:00:00'");
        insertSchedule(db, 5, "'08:00:00'");
    }

    // CREAR JORNADAS

    private static void insertSchedule(
            AppDatabase db,
            int employeeId,
            String startTime
    ) throws SQLException {

        update(
                db,
                "INSERT INTO schedule "
                        + "(employee_id,start_date,end_date,shift_type,"
                        + "monday_start,tuesday_start,wednesday_start,"
                        + "thursday_start,friday_start,saturday_start,"
                        + "sunday_start) VALUES "
                        + "(?,DATEADD('DAY',-7,CURRENT_DATE),"
                        + "DATEADD('DAY',30,CURRENT_DATE),"
                        + "'MORNING',"
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ")",
                employeeId
        );
    }

    // MÉTODOS AUXILIARES

    private static void update(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection c = db.getConnection()) {

            new QueryRunner().update(
                    c,
                    sql,
                    values
            );
            c.commit();
        }
    }

    private static List<Object[]> query(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection c = db.getConnection()) {

            return new QueryRunner().query(
                    c,
                    sql,
                    new ArrayListHandler(),
                    values
            );
        }
    }

    private static Object[] single(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        List<Object[]> rows = query(
                db,
                sql,
                values
        );

        assertEquals(
                1,
                rows.size(),
                "Se esperaba exactamente una fila: " + sql
        );

        return rows.get(0);
    }

    private static int count(
            AppDatabase db,
            String table
    ) throws SQLException {

        return number(
                single(
                        db,
                        "SELECT COUNT(*) FROM " + table
                )[0]
        );
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }

    private static int assignee(
            AppDatabase db,
            int incidentId
    ) throws SQLException {

        return number(
                single(
                        db,
                        "SELECT assignee_id FROM incident WHERE id=?",
                        incidentId
                )[0]
        );
    }

    private static String status(
            AppDatabase db,
            int incidentId
    ) throws SQLException {

        return (String) single(
                db,
                "SELECT status FROM incident WHERE id=?",
                incidentId
        )[0];
    }
}
