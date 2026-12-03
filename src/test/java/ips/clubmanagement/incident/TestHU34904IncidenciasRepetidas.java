package ips.clubmanagement.incident;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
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
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración de las incidencias repetidas.
 * Cada escenario se ejecuta en un proceso independiente
 * para aislar la base de datos H2.
 */
public class TestHU34904IncidenciasRepetidas {

    private static final int ANA = 2;
    private static final int BRUNO = 3;
    private static final int OTRO = 5;

    @TempDir
    Path directory;

    @ParameterizedTest(name = "Incidencias repetidas - {0}")
    @ValueSource(strings = {
            "duplicateResult",
            "reporterRegistered",
            "bothCanSeeIncident",
            "reporterCanReadActivity",
            "reporterCanComment",
            "outsiderHasNoAccess",
            "sameReporterOnlyOnce",
            "rollbackReporterOnFailure"
    })
    void duplicatedIncidents(String scenario) throws Exception {

        Path resources = directory.resolve("src/main/resources");

        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.createDirectories(resources.resolve("queries"));

        Files.writeString(
                resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url=jdbc:h2:mem:repeatedIncidents;"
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

        String absoluteClasspath = Arrays.stream(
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
                TestHU34904IncidenciasRepetidas.class.getName(),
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

            // Ana crea una incidencia y Bruno comunica la misma
            case "duplicateResult" -> {

                IncidentService.IncidentCreationResult first =
                        service.createIncidentDetailed(
                                ANA, 1, IncidentType.FACILITIES,
                                "Fuga de agua"
                        );

                IncidentService.IncidentCreationResult second =
                        service.createIncidentDetailed(
                                BRUNO, 1, IncidentType.FACILITIES,
                                "También he visto la fuga"
                        );

                assertFalse(first.duplicate());
                assertTrue(second.duplicate());
                assertEquals(first.id(), second.id());

                assertEquals(1, count(db, "incident"));
                assertEquals(1, count(db, "incident_comment"));

                assertEquals(
                        "Fuga de agua",
                        single(db,
                                "SELECT description FROM incident WHERE id=?",
                                first.id())[0]
                );
            }

            // Bruno queda registrado como participante
            case "reporterRegistered" -> {

                int id = createAndRepeat(service);

                assertEquals(1, count(db, "incident_reporter"));

                Object[] reporter = single(
                        db,
                        "SELECT incident_id,employee_id "
                                + "FROM incident_reporter"
                );

                assertEquals(id, number(reporter[0]));
                assertEquals(BRUNO, number(reporter[1]));

                assertEquals(
                        ANA,
                        number(single(db,
                                "SELECT creator_id FROM incident WHERE id=?",
                                id)[0])
                );
            }

            // La incidencia aparece en Mis incidencias de ambos
            case "bothCanSeeIncident" -> {

                int id = createAndRepeat(service);

                List<IncidentDto> anaIncidents =
                        service.findIncidentsCreatedBy(ANA);

                List<IncidentDto> brunoIncidents =
                        service.findIncidentsCreatedBy(BRUNO);

                assertTrue(containsIncident(anaIncidents, id));
                assertTrue(containsIncident(brunoIncidents, id));

                assertEquals(1, count(db, "incident"));
            }

            // Bruno puede consultar comentarios e historial
            case "reporterCanReadActivity" -> {

                int id = createAndRepeat(service);

                List<IncidentCommentDto> comments =
                        service.findIncidentComments(id, BRUNO);

                assertEquals(1, comments.size());

                assertEquals(
                        "Segundo aviso",
                        comments.get(0).content()
                );

                assertFalse(
                        service.findIncidentHistory(id, BRUNO).isEmpty()
                );
            }

            // Bruno puede aportar información adicional
            case "reporterCanComment" -> {

                int id = createAndRepeat(service);

                service.addComment(
                        id,
                        BRUNO,
                        "La fuga está empeorando"
                );

                assertEquals(2, count(db, "incident_comment"));

                Object[] comment = single(
                        db,
                        "SELECT author_id,content FROM incident_comment "
                                + "WHERE incident_id=? AND content=?",
                        id,
                        "La fuga está empeorando"
                );

                assertEquals(BRUNO, number(comment[0]));
                assertEquals("La fuga está empeorando", comment[1]);

                assertEquals(1, count(db, "incident"));
            }

            // Un empleado ajeno no puede consultar ni comentar
            case "outsiderHasNoAccess" -> {

                int id = createAndRepeat(service);

                assertFalse(containsIncident(
                        service.findIncidentsCreatedBy(OTRO), id
                ));

                assertThrows(
                        RuntimeException.class,
                        () -> service.addComment(
                                id, OTRO, "Comentario no autorizado"
                        )
                );

                assertThrows(
                        RuntimeException.class,
                        () -> service.findIncidentComments(id, OTRO)
                );

                assertThrows(
                        RuntimeException.class,
                        () -> service.findIncidentHistory(id, OTRO)
                );

                assertEquals(1, count(db, "incident_comment"));
            }

            // Si Bruno repite varias veces, solo se registra una vez
            case "sameReporterOnlyOnce" -> {

                int id = createAndRepeat(service);

                int again = service.createIncident(
                        BRUNO,
                        1,
                        IncidentType.FACILITIES,
                        "Tercer aviso"
                );

                assertEquals(id, again);
                assertEquals(1, count(db, "incident"));
                assertEquals(1, count(db, "incident_reporter"));
                assertEquals(2, count(db, "incident_comment"));

                List<IncidentDto> own =
                        service.findIncidentsCreatedBy(BRUNO);

                assertEquals(
                        1,
                        own.stream().filter(i -> i.id() == id).count()
                );
            }

            // Si falla el comentario, se revierte también el participante
            case "rollbackReporterOnFailure" -> {

                int id = service.createIncident(
                        ANA,
                        1,
                        IncidentType.FACILITIES,
                        "Primera incidencia"
                );

                update(
                        db,
                        "ALTER TABLE incident_comment "
                                + "ADD CONSTRAINT reject_comment "
                                + "CHECK (content <> 'BLOQUEADO')"
                );

                assertThrows(
                        RuntimeException.class,
                        () -> service.createIncident(
                                BRUNO,
                                1,
                                IncidentType.FACILITIES,
                                "BLOQUEADO"
                        )
                );

                assertEquals(1, count(db, "incident"));
                assertEquals(0, count(db, "incident_reporter"));
                assertEquals(0, count(db, "incident_comment"));

                assertFalse(containsIncident(
                        service.findIncidentsCreatedBy(BRUNO), id
                ));
            }

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + args[0]
            );
        }
    }

    private static int createAndRepeat(IncidentService service) {

        int id = service.createIncident(
                ANA,
                1,
                IncidentType.FACILITIES,
                "Fuga de agua"
        );

        int repeated = service.createIncident(
                BRUNO,
                1,
                IncidentType.FACILITIES,
                "Segundo aviso"
        );

        assertEquals(id, repeated);

        return id;
    }

    private static boolean containsIncident(
            List<IncidentDto> incidents,
            int id
    ) {
        return incidents.stream().anyMatch(i -> i.id() == id);
    }

    // Datos iniciales, siguiendo TestHU34904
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
                        + "(5,'Otro equipo','EMPLOYEE',TRUE,2)"
        );

        update(
                db,
                "INSERT INTO facility("
                        + "id,name,type,team_id) VALUES "
                        + "(1,'Pool','POOL',1),"
                        + "(2,'Gym','GYM',1)"
        );

        insertSchedule(db, ANA);
        insertSchedule(db, BRUNO);
        insertSchedule(db, OTRO);
    }

    private static void insertSchedule(
            AppDatabase db,
            int employeeId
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
                        + "'08:00:00','08:00:00','08:00:00',"
                        + "'08:00:00','08:00:00','08:00:00',"
                        + "'08:00:00')",
                employeeId
        );
    }

    private static void update(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection conn = db.getConnection()) {
            new QueryRunner().update(conn, sql, values);
            conn.commit();
        }
    }

    private static List<Object[]> query(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection conn = db.getConnection()) {
            return new QueryRunner().query(
                    conn,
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

        List<Object[]> rows = query(db, sql, values);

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

        return number(single(
                db,
                "SELECT COUNT(*) FROM " + table
        )[0]);
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }
}
