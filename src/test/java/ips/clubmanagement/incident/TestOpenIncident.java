package ips.clubmanagement.incident;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.IncidentType;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.ui.ClubManagementWindow;
import ips.clubmanagement.ui.CreateIncidentPanel;
import ips.clubmanagement.ui.EmployeePanel;
import ips.clubmanagement.ui.MyIncidentsPanel;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.Component;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class TestOpenIncident {

    @TempDir
    Path directory;


    @ParameterizedTest
    @ValueSource(strings = {
            "create",
            "duplicate",
            "closedAndPreviousDay",
            "validation",
            "noAssignee",
            "comments",
            "facilitiesAndUi"
    })
    void runsAgainstIsolatedDatabase(String scenario) throws Exception {

        Path resources =
                directory.resolve("src/main/resources");

        Files.createDirectories(
                resources.resolve("config")
        );

        Files.createDirectories(
                resources.resolve("sqlScripts")
        );

        Files.writeString(
                resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url="
                        + "jdbc:h2:mem:incidents;"
                        + "MODE=MySQL;"
                        + "DB_CLOSE_DELAY=-1\n"
        );

        Files.copy(
                Path.of(
                        "src/main/resources/sqlScripts/reset.sql"
                ),
                resources.resolve(
                        "sqlScripts/reset.sql"
                )
        );

        Path queries = resources.resolve("queries");
        Files.createDirectories(queries);
        try (var queryFiles = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path queryFile : queryFiles.filter(path -> path.toString().endsWith(".properties")).toList()) {
                Files.copy(queryFile, queries.resolve(queryFile.getFileName()));
            }
        }

        Path output =
                directory.resolve("result.txt");

        String javaExecutable =
                Path.of(
                        System.getProperty("java.home"),
                        "bin",
                        "java"
                ).toString();

        String classpath =
                System.getProperty(
                        "surefire.test.class.path",
                        System.getProperty(
                                "java.class.path"
                        )
                );

        Process process =
                new ProcessBuilder(
                        javaExecutable,
                        "-Djava.awt.headless=true",
                        "-cp",
                        classpath,
                        TestOpenIncident.class.getName(),
                        scenario
                )
                        .directory(
                                directory.toFile()
                        )
                        .redirectErrorStream(true)
                        .redirectOutput(
                                output.toFile()
                        )
                        .start();

        try {

            assertTrue(
                    process.waitFor(
                            30,
                            TimeUnit.SECONDS
                    ),
                    "Timed out: " + scenario
            );

            assertEquals(
                    0,
                    process.exitValue(),
                    Files.readString(output)
            );

        } finally {

            if (process.isAlive()) {
                process.destroyForcibly()
                        .waitFor();
            }
        }
    }


    public static void main(String[] args)
            throws Exception {

        AppDatabase database =
                new AppDatabase();

        database.createDatabase(false);


        /*
         * -----------------------------
         * Datos iniciales
         * -----------------------------
         */

        executeUpdate(
                database,
                "insert into team "
                        + "(id, name) "
                        + "values (1, 'Team')"
        );

        executeUpdate(
                database,
                "insert into employee "
                        + "(id, name, role, is_active) "
                        + "values "
                        + "(1, 'Admin', 'ADMIN', true), "
                        + "(2, 'Ana', 'EMPLOYEE', true), "
                        + "(3, 'Bruno', 'EMPLOYEE', true), "
                        + "(4, 'Inactive', 'EMPLOYEE', false)"
        );

        executeUpdate(
                database,
                "insert into facility "
                        + "(id, name, type, team_id) "
                        + "values "
                        + "(1, 'Pool', 'POOL', 1), "
                        + "(2, 'Gym', 'GYM', 1)"
        );


        IncidentService service =
                Factories.service.forIncident();


        switch (args[0]) {

            /*
             * ==========================================
             * CREAR INCIDENCIA
             * ==========================================
             */
            case "create" -> {

                int incidentId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.FACILITIES,
                                "Leak"
                        );

                assertTrue(incidentId > 0);


                Object[] incident =
                        executeQuery(
                                database,
                                "select "
                                        + "creator_id, "
                                        + "facility_id, "
                                        + "assignee_id, "
                                        + "type, "
                                        + "status, "
                                        + "description, "
                                        + "created_at "
                                        + "from incident "
                                        + "where id = ?",
                                incidentId
                        ).get(0);


                assertArrayEquals(
                        new Object[]{
                                2,
                                1,
                                2,
                                "FACILITIES",
                                "ASSIGNED",
                                "Leak"
                        },
                        Arrays.copyOf(
                                incident,
                                6
                        )
                );

                assertNotNull(
                        incident[6]
                );


                List<Object[]> history =
                        executeQuery(
                                database,
                                "select "
                                        + "author_id, "
                                        + "change_type, "
                                        + "previous_value, "
                                        + "new_value "
                                        + "from incident_history "
                                        + "where incident_id = ? "
                                        + "order by id",
                                incidentId
                        );


                assertEquals(
                        2,
                        history.size()
                );

                assertArrayEquals(
                        new Object[]{
                                null,
                                "ASSIGNMENT",
                                null,
                                "2"
                        },
                        history.get(0)
                );

                assertArrayEquals(
                        new Object[]{
                                null,
                                "STATUS",
                                "OPEN",
                                "ASSIGNED"
                        },
                        history.get(1)
                );


                int secondId =
                        service.createIncident(
                                2,
                                2,
                                IncidentType.FACILITIES,
                                "Equipment"
                        );


                int secondAssignee =
                        ((Number) executeQuery(
                                database,
                                "select assignee_id "
                                        + "from incident "
                                        + "where id = ?",
                                secondId
                        ).get(0)[0]).intValue();


                assertEquals(
                        3,
                        secondAssignee
                );


                assertEquals(
                        2,
                        service
                                .findIncidentsCreatedBy(2)
                                .size()
                );

                assertTrue(
                        service
                                .findIncidentsCreatedBy(3)
                                .isEmpty()
                );
            }


            /*
             * ==========================================
             * INCIDENCIA DUPLICADA
             * ==========================================
             */
            case "duplicate" -> {

                int incidentId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.FACILITIES,
                                "Leak"
                        );


                executeUpdate(
                        database,
                        "update incident "
                                + "set status = 'PENDING_REPLY' "
                                + "where id = ?",
                        incidentId
                );


                int duplicateId =
                        service.createIncident(
                                3,
                                1,
                                IncidentType.FACILITIES,
                                "More details"
                        );


                assertEquals(
                        incidentId,
                        duplicateId
                );


                assertEquals(
                        1,
                        count(
                                database,
                                "incident"
                        )
                );


                assertEquals(
                        2,
                        count(
                                database,
                                "incident_history"
                        )
                );


                List<Object[]> comments =
                        executeQuery(
                                database,
                                "select "
                                        + "incident_id, "
                                        + "author_id, "
                                        + "content "
                                        + "from incident_comment"
                        );


                assertEquals(
                        1,
                        comments.size()
                );


                assertArrayEquals(
                        new Object[]{
                                incidentId,
                                3,
                                "More details"
                        },
                        comments.get(0)
                );


                String status =
                        (String) executeQuery(
                                database,
                                "select status "
                                        + "from incident "
                                        + "where id = ?",
                                incidentId
                        ).get(0)[0];


                assertEquals(
                        "PENDING_REPLY",
                        status
                );
            }


            /*
             * ==========================================
             * CERRADA / DÍA ANTERIOR
             * ==========================================
             */
            case "closedAndPreviousDay" -> {

                int closedId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.FACILITIES,
                                "Closed"
                        );


                executeUpdate(
                        database,
                        "update incident "
                                + "set status = 'CLOSED' "
                                + "where id = ?",
                        closedId
                );


                int oldId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.FACILITIES,
                                "Yesterday"
                        );


                assertNotEquals(
                        closedId,
                        oldId
                );


                executeUpdate(
                        database,
                        "update incident "
                                + "set created_at = "
                                + "DATEADD('DAY', -1, CURRENT_DATE) "
                                + "where id = ?",
                        oldId
                );


                int currentId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.FACILITIES,
                                "Today"
                        );


                assertNotEquals(
                        oldId,
                        currentId
                );


                assertEquals(
                        3,
                        count(
                                database,
                                "incident"
                        )
                );
            }


            /*
             * ==========================================
             * VALIDACIONES
             * ==========================================
             */
            case "validation" -> {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                0,
                                1,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2,
                                0,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2,
                                1,
                                null,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2,
                                1,
                                IncidentType.OTHER,
                                null
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2,
                                1,
                                IncidentType.OTHER,
                                " \n "
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                4,
                                1,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                99,
                                1,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2,
                                99,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service
                                .findIncidentsCreatedBy(4)
                );


                assertEquals(
                        0,
                        count(
                                database,
                                "incident"
                        )
                );

                assertEquals(
                        0,
                        count(
                                database,
                                "incident_comment"
                        )
                );

                assertEquals(
                        0,
                        count(
                                database,
                                "incident_history"
                        )
                );
            }


            /*
             * ==========================================
             * SIN EMPLEADO PARA ASIGNAR
             * ==========================================
             */
            case "noAssignee" -> {

                executeUpdate(
                        database,
                        "update employee "
                                + "set is_active = false "
                                + "where role = 'EMPLOYEE'"
                );


                assertThrows(
                        IllegalStateException.class,
                        () -> service.createIncident(
                                1,
                                1,
                                IncidentType.OTHER,
                                "Text"
                        )
                );


                assertEquals(
                        0,
                        count(
                                database,
                                "incident"
                        )
                );
            }


            /*
             * ==========================================
             * COMENTARIOS
             * ==========================================
             */
            case "comments" -> {

                int incidentId =
                        service.createIncident(
                                2,
                                1,
                                IncidentType.OTHER,
                                "Text"
                        );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                incidentId,
                                3,
                                "Text"
                        )
                );


                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.addComment(
                                incidentId,
                                2,
                                " "
                        )
                );


                assertEquals(
                        0,
                        count(
                                database,
                                "incident_comment"
                        )
                );


                executeUpdate(
                        database,
                        "update incident "
                                + "set status = 'PENDING_REPLY' "
                                + "where id = ?",
                        incidentId
                );


                service.addComment(
                        incidentId,
                        2,
                        "Reply"
                );


                assertEquals(
                        1,
                        count(
                                database,
                                "incident_comment"
                        )
                );


                assertEquals(
                        3,
                        count(
                                database,
                                "incident_history"
                        )
                );


                String status =
                        (String) executeQuery(
                                database,
                                "select status "
                                        + "from incident "
                                        + "where id = ?",
                                incidentId
                        ).get(0)[0];


                assertEquals(
                        "ASSIGNED",
                        status
                );
            }


            /*
             * ==========================================
             * INSTALACIONES + UI
             * ==========================================
             */
            case "facilitiesAndUi" -> {

                List<Facility> facilities =
                        service.findAllFacilities();


                assertEquals(
                        List.of(
                                "Gym",
                                "Pool"
                        ),
                        facilities.stream()
                                .map(
                                        Facility::getName
                                )
                                .toList()
                );


                assertEquals(
                        2,
                        facilities
                                .get(0)
                                .getId()
                );


                assertEquals(
                        FacilityType.GYM,
                        facilities
                                .get(0)
                                .getType()
                );


                SwingUtilities.invokeAndWait(
                        () -> {

                            CreateIncidentPanel panel =
                                    new CreateIncidentPanel(new EmployeePanel(new ClubManagementWindow()));

                            JPanel form =
                                    (JPanel) panel
                                            .getComponent(0);

                            Component selector =
                                    form.getComponent(1);

                            JComboBox<?> facilitiesBox =
                                    (JComboBox<?>) selector;


                            assertEquals(
                                    2,
                                    facilitiesBox.getItemCount()
                            );


                            assertEquals(
                                    "Gym",
                                    ((Facility)
                                            facilitiesBox
                                                    .getItemAt(0))
                                            .getName()
                            );


                            assertDoesNotThrow(
                                    MyIncidentsPanel::new
                            );
                        }
                );
            }


            default ->
                    throw new IllegalArgumentException(
                            args[0]
                    );
        }
    }


    /*
     * =====================================================
     * MÉTODOS AUXILIARES PARA BD
     * =====================================================
     */


    private static void executeUpdate(
            AppDatabase database,
            String sql,
            Object... params)
            throws SQLException {

        try (Connection conn =
                     database.getConnection()) {

            QueryRunner runner =
                    new QueryRunner();

            runner.update(
                    conn,
                    sql,
                    params
            );
        }
    }


    private static List<Object[]> executeQuery(
            AppDatabase database,
            String sql,
            Object... params)
            throws SQLException {

        try (Connection conn =
                     database.getConnection()) {

            QueryRunner runner =
                    new QueryRunner();

            return runner.query(
                    conn,
                    sql,
                    new ArrayListHandler(),
                    params
            );
        }
    }


    private static int count(
            AppDatabase database,
            String table)
            throws SQLException {

        List<Object[]> result =
                executeQuery(
                        database,
                        "select count(*) from "
                                + table
                );

        return ((Number)
                result.get(0)[0])
                .intValue();
    }
}
