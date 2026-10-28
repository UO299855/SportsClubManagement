package ips.clubmanagement.swimmingpool;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.swimmingpool.commands.CheckPoolValues;
import ips.clubmanagement.model.service.swimmingpool.commands.FindSwimmingpools;
import ips.clubmanagement.model.service.swimmingpool.commands.GetIncidentMessage;
import ips.clubmanagement.model.service.swimmingpool.commands.MakesSense;
import ips.clubmanagement.model.service.swimmingpool.commands.RecordWaterMeasurement;
import org.apache.commons.dbutils.QueryRunner;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HU: como empleado del club quiero monitorizar el agua de las piscinas.
 *
 * <p>Se comprueban los cinco parámetros (pH, cloro libre, alcalinidad, ácido cianúrico y
 * dureza cálcica), sus umbrales y que, cuando alguno se cruza, se guarde la medición y se
 * abra una incidencia indicando el motivo.</p>
 */
class TestPoolWaterMonitoring {

    /**
     * Hora de inicio de la jornada usada para que el empleado esté disponible en el momento
     * de abrir la incidencia (la asignación automática exige una jornada vigente).
     */
    private static final LocalTime SHIFT_START = LocalTime.now().truncatedTo(ChronoUnit.HOURS);

    private Connection conn;

    @BeforeEach
    void prepareDatabase() throws Exception {
        conn = DriverManager.getConnection(
                "jdbc:h2:mem:pool-" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try (var reader = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reader);
        }
        sql("INSERT INTO team(id,name) VALUES(1,'Socorrismo')");
        sql("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days,team_id) "
                + "VALUES(1,'Andrés','EMPLOYEE',TRUE,22,11,1)");
        sql("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days,team_id) "
                + "VALUES(2,'Admin','ADMIN',TRUE,22,11,1)");
        sql("INSERT INTO facility(id,name,type,team_id) VALUES(1,'Piscina grande','POOL',1)");
        sql("INSERT INTO facility(id,name,type,team_id) VALUES(2,'Gimnasio','GYM',1)");
        sql("INSERT INTO schedule(employee_id,start_date,end_date,shift_type,monday_start,tuesday_start,"
                        + "wednesday_start,thursday_start,friday_start,saturday_start) "
                        + "VALUES(1,?,?,'FULL_TIME',?,?,?,?,?,?)",
                LocalDate.now().minusDays(7), LocalDate.now().plusDays(30),
                SHIFT_START, SHIFT_START, SHIFT_START, SHIFT_START, SHIFT_START, SHIFT_START);
    }

    @AfterEach
    void closeDatabase() throws Exception {
        if (conn != null) {
            conn.close();
        }
    }

    // ------------------------------------------------------------------------------------
    // Umbrales de los cinco parámetros
    // ------------------------------------------------------------------------------------

    @Test
    void aceptaUnaMedicionConTodosLosValoresDentroDeLosLimites() {
        WaterMeasurement measurement = validMeasurement();

        assertTrue(new CheckPoolValues(measurement).execute());
        assertEquals("", new GetIncidentMessage(measurement).execute());
        assertTrue(new MakesSense(measurement).execute());
    }

    @ParameterizedTest(name = "acepta el límite {0}")
    @ValueSource(strings = {
            "phMínimo", "phMáximo",
            "cloroMínimo", "cloroMáximo",
            "alcalinidadMínima", "alcalinidadMáxima",
            "cianúricoMínimo", "cianúricoCasiMáximo",
            "calcioMínimo", "calcioMáximo"
    })
    void aceptaLosValoresQueEstanJustoEnElLimite(String scenario) {
        WaterMeasurement measurement = validMeasurement();
        switch (scenario) {
            case "phMínimo" -> measurement.setPh(new BigDecimal("6.0"));
            case "phMáximo" -> measurement.setPh(new BigDecimal("9.0"));
            case "cloroMínimo" -> measurement.setFreeChlorine(new BigDecimal("0.01"));
            case "cloroMáximo" -> measurement.setFreeChlorine(new BigDecimal("4.99"));
            case "alcalinidadMínima" -> measurement.setAlkalinity(new BigDecimal("40"));
            case "alcalinidadMáxima" -> measurement.setAlkalinity(new BigDecimal("200"));
            case "cianúricoMínimo" -> measurement.setCyanuricAcid(new BigDecimal("0"));
            case "cianúricoCasiMáximo" -> measurement.setCyanuricAcid(new BigDecimal("74.99"));
            case "calcioMínimo" -> measurement.setCalciumHardness(new BigDecimal("50"));
            case "calcioMáximo" -> measurement.setCalciumHardness(new BigDecimal("899"));
            default -> fail("Escenario desconocido: " + scenario);
        }

        assertTrue(new CheckPoolValues(measurement).execute(), scenario);
        assertEquals("", new GetIncidentMessage(measurement).execute(), scenario);
    }

    @ParameterizedTest(name = "rechaza {0}")
    @ValueSource(strings = {
            "phPorDebajo", "phPorEncima",
            "cloroCero", "cloroEnElLímite", "cloroNegativo",
            "alcalinidadPorDebajo", "alcalinidadPorEncima",
            "cianúricoEnElLímite", "cianúricoPorEncima",
            "calcioPorDebajo", "calcioPorEncima"
    })
    void rechazaLosValoresQueCruzanLosUmbrales(String scenario) {
        WaterMeasurement measurement = validMeasurement();
        switch (scenario) {
            case "phPorDebajo" -> measurement.setPh(new BigDecimal("5.99"));
            case "phPorEncima" -> measurement.setPh(new BigDecimal("9.01"));
            case "cloroCero" -> measurement.setFreeChlorine(new BigDecimal("0"));
            case "cloroEnElLímite" -> measurement.setFreeChlorine(new BigDecimal("5.0"));
            case "cloroNegativo" -> measurement.setFreeChlorine(new BigDecimal("-0.1"));
            case "alcalinidadPorDebajo" -> measurement.setAlkalinity(new BigDecimal("39.99"));
            case "alcalinidadPorEncima" -> measurement.setAlkalinity(new BigDecimal("200.01"));
            case "cianúricoEnElLímite" -> measurement.setCyanuricAcid(new BigDecimal("75"));
            case "cianúricoPorEncima" -> measurement.setCyanuricAcid(new BigDecimal("90"));
            case "calcioPorDebajo" -> measurement.setCalciumHardness(new BigDecimal("49.99"));
            case "calcioPorEncima" -> measurement.setCalciumHardness(new BigDecimal("899.01"));
            default -> fail("Escenario desconocido: " + scenario);
        }

        assertFalse(new CheckPoolValues(measurement).execute(), scenario);
        assertFalse(new GetIncidentMessage(measurement).execute().isBlank(), scenario);
    }

    @Test
    void elMotivoDeLaIncidenciaIndicaElParámetroElRangoYElValorMedido() {
        WaterMeasurement measurement = validMeasurement();
        measurement.setFreeChlorine(new BigDecimal("5.0"));

        String message = new GetIncidentMessage(measurement).execute();

        assertTrue(message.contains("cloro libre"), message);
        // El rango se formatea con el locale por defecto (coma o punto decimal).
        assertTrue(message.contains("0.0 - 5.0") || message.contains("0,0 - 5,0"), message);
        assertTrue(message.contains("Valor medido: 5.0"), message);
        assertEquals(1, message.lines().count(), message);
    }

    @Test
    void elMotivoDeLaIncidenciaIncluyeTodosLosParámetrosFueraDeRango() {
        WaterMeasurement measurement = measurement("5.5", "0.0", "39.99", "75", "900");

        String message = new GetIncidentMessage(measurement).execute();

        assertTrue(message.contains("pH"), message);
        assertTrue(message.contains("5.5"), message);
        assertTrue(message.contains("cloro libre"), message);
        assertTrue(message.contains("alcalinidad"), message);
        assertTrue(message.contains("39.99"), message);
        // El literal del parámetro contiene una secuencia de escape concreta en el código fuente.
        assertTrue(message.contains("cido cian"), message);
        assertTrue(message.contains("dureza del calcio"), message);
        assertTrue(message.contains("900"), message);
        assertEquals(5, message.lines().count(), message);
    }

    @Test
    void losValoresFisicamenteImposiblesNoTienenSentido() {
        WaterMeasurement measurement = validMeasurement();
        measurement.setPh(new BigDecimal("14.5"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setPh(BigDecimal.ZERO);
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setFreeChlorine(new BigDecimal("-1"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setAlkalinity(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setCyanuricAcid(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());

        measurement = validMeasurement();
        measurement.setCalciumHardness(new BigDecimal("10000.01"));
        assertFalse(new MakesSense(measurement).execute());
    }

    // ------------------------------------------------------------------------------------
    // Registro de la medición y apertura de la incidencia
    // ------------------------------------------------------------------------------------

    @Test
    void guardaLaMedicionSinAbrirIncidenciaCuandoTodoEstaCorrecto() throws Exception {
        assertNull(new RecordWaterMeasurement(validMeasurement()).execute(conn));

        assertEquals(1L, value("SELECT COUNT(*) FROM water_measurement"));
        assertEquals(0L, value("SELECT COUNT(*) FROM incident"));
        assertEquals(7.2, decimal("SELECT ph FROM water_measurement"), 0.001);
        assertEquals(1.5, decimal("SELECT free_chlorine FROM water_measurement"), 0.001);
        assertEquals(80.0, decimal("SELECT alkalinity FROM water_measurement"), 0.001);
        assertEquals(30.0, decimal("SELECT cyanuric_acid FROM water_measurement"), 0.001);
        assertEquals(300.0, decimal("SELECT calcium_hardness FROM water_measurement"), 0.001);
        assertNotNull(value("SELECT measured_at FROM water_measurement"));
    }

    @Test
    void guardaLaMedicionYNotificaAbriendoUnaIncidenciaConElMotivo() throws Exception {
        WaterMeasurement measurement = validMeasurement();
        measurement.setPh(new BigDecimal("9.5"));

        assertNotNull(new RecordWaterMeasurement(measurement).execute(conn));

        assertEquals(1L, value("SELECT COUNT(*) FROM water_measurement"));
        assertEquals(1L, value("SELECT COUNT(*) FROM incident"));

        Object[] incident = single(
                "SELECT facility_id, creator_id, assignee_id, type, status, description "
                        + "FROM incident");
        assertEquals(1, number(incident[0]));
        assertEquals(1, number(incident[1]));
        assertEquals(1, number(incident[2]));
        assertEquals("FACILITIES", incident[3]);
        assertEquals("ASSIGNED", incident[4]);

        String description = (String) incident[5];
        assertTrue(description.contains("pH"), description);
        assertTrue(description.contains("9.5"), description);

        assertEquals(2L, value("SELECT COUNT(*) FROM incident_history"));
        assertEquals(1L, value("SELECT COUNT(*) FROM incident_history WHERE change_type='ASSIGNMENT'"));
        assertEquals(1L, value("SELECT COUNT(*) FROM incident_history WHERE change_type='STATUS' "
                + "AND previous_value='OPEN' AND new_value='ASSIGNED'"));
    }

    @Test
    void unaMedicionConVariosParámetrosFueraDeRangoAbreUnaSolaIncidenciaConTodosLosMotivos()
            throws Exception {
        WaterMeasurement measurement = measurement("5.5", "0", "39.99", "75", "900");

        assertNotNull(new RecordWaterMeasurement(measurement).execute(conn));

        assertEquals(1L, value("SELECT COUNT(*) FROM incident"));
        String description = (String) value("SELECT description FROM incident");
        assertTrue(description.contains("pH"), description);
        assertTrue(description.contains("cloro libre"), description);
        assertTrue(description.contains("alcalinidad"), description);
        assertTrue(description.contains("cido cian"), description);
        assertTrue(description.contains("dureza del calcio"), description);
    }

    @Test
    void noDuplicaLosAvisosDeLaMismaPiscinaDuranteElMismoDia() throws Exception {
        WaterMeasurement first = validMeasurement();
        first.setPh(new BigDecimal("9.5"));
        assertNotNull(new RecordWaterMeasurement(first).execute(conn));

        WaterMeasurement second = validMeasurement();
        second.setFreeChlorine(new BigDecimal("0"));
        assertNotNull(new RecordWaterMeasurement(second).execute(conn));

        assertEquals(2L, value("SELECT COUNT(*) FROM water_measurement"));
        assertEquals(1L, value("SELECT COUNT(*) FROM incident"));
        assertEquals(1L, value("SELECT COUNT(*) FROM incident_comment"));
        assertTrue(((String) value("SELECT description FROM incident")).contains("pH"));
        assertTrue(((String) value("SELECT content FROM incident_comment")).contains("cloro libre"));
    }

    // ------------------------------------------------------------------------------------
    // Selección de piscinas del equipo
    // ------------------------------------------------------------------------------------

    @Test
    void exigeUnEquipoConIdentificadorParaBuscarPiscinas() {
        assertThrows(IllegalArgumentException.class, () -> new FindSwimmingpools(null));
        assertThrows(IllegalArgumentException.class, () -> new FindSwimmingpools(new Team()));
    }

    @Test
    void soloDevuelveLasPiscinasDelEquipoDelEmpleado(@TempDir Path directory) throws Exception {
        prepareIsolatedApplication(directory);

        runApplication(directory, "soloPiscinasDelEquipo");
    }

    public static void main(String[] args) throws Exception {
        AppDatabase database = new AppDatabase();
        database.createDatabase(false);
        try (Connection connection = database.getConnection()) {
            new QueryRunner().update(connection, "INSERT INTO team(id,name) VALUES(1,'Socorrismo'),(2,'Recepción')");
            new QueryRunner().update(connection, "INSERT INTO employee(id,name,role,is_active,team_id) "
                    + "VALUES(1,'Andrés','EMPLOYEE',TRUE,1)");
            new QueryRunner().update(connection, "INSERT INTO facility(id,name,type,team_id) VALUES "
                    + "(1,'Piscina uno','POOL',1),"
                    + "(2,'Gimnasio','GYM',1),"
                    + "(3,'Piscina dos','POOL',2)");
            connection.commit();
        }

        Team team = new Team();
        team.setId(1);
        team.setName("Socorrismo");

        switch (args[0]) {
            case "soloPiscinasDelEquipo" -> {
                List<Facility> facilities =
                        Factories.service.createPoolMonitor().findSwimmingPools(team);
                assertEquals(1, facilities.size());
                assertEquals(Integer.valueOf(1), facilities.get(0).getId());
                assertEquals("Piscina uno", facilities.get(0).getName());
                assertEquals(FacilityType.POOL, facilities.get(0).getType());
                assertEquals(Integer.valueOf(1), facilities.get(0).getTeam().getId());

                Team otherTeam = new Team();
                otherTeam.setId(2);
                otherTeam.setName("Recepción");
                List<Facility> otherFacilities =
                        Factories.service.createPoolMonitor().findSwimmingPools(otherTeam);
                assertEquals(1, otherFacilities.size());
                assertEquals("Piscina dos", otherFacilities.get(0).getName());
            }
            default -> fail("Escenario desconocido: " + args[0]);
        }
    }

    // ------------------------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------------------------

    private WaterMeasurement validMeasurement() {
        return measurement("7.2", "1.5", "80", "30", "300");
    }

    private WaterMeasurement measurement(
            String ph, String freeChlorine, String alkalinity,
            String cyanuricAcid, String calciumHardness) {

        Team team = new Team();
        team.setId(1);
        team.setName("Socorrismo");

        Facility facility = new Facility();
        facility.setId(1);
        facility.setName("Piscina grande");
        facility.setType(FacilityType.POOL);
        facility.setTeam(team);

        Employee employee = new Employee();
        employee.setId(1);
        employee.setName("Andrés");
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);
        employee.setTeam(team);

        WaterMeasurement measurement = new WaterMeasurement();
        measurement.setFacility(facility);
        measurement.setEmployee(employee);
        measurement.setPh(new BigDecimal(ph));
        measurement.setFreeChlorine(new BigDecimal(freeChlorine));
        measurement.setAlkalinity(new BigDecimal(alkalinity));
        measurement.setCyanuricAcid(new BigDecimal(cyanuricAcid));
        measurement.setCalciumHardness(new BigDecimal(calciumHardness));
        return measurement;
    }

    private void sql(String query, Object... values) throws SQLException {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private Object value(String query) throws SQLException {
        return single(query)[0];
    }

    private double decimal(String query) throws SQLException {
        return ((Number) value(query)).doubleValue();
    }

    private Object[] single(String query) throws SQLException {
        try (var statement = conn.createStatement(); ResultSet result = statement.executeQuery(query)) {
            assertTrue(result.next(), "No hay filas para: " + query);
            int columns = result.getMetaData().getColumnCount();
            Object[] row = new Object[columns];
            for (int i = 0; i < columns; i++) {
                row[i] = result.getObject(i + 1);
            }
            assertFalse(result.next(), "Se esperaba una única fila para: " + query);
            return row;
        }
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }

    private static void prepareIsolatedApplication(Path directory) throws Exception {
        Path resources = directory.resolve("src/main/resources");
        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.createDirectories(resources.resolve("queries"));
        Files.writeString(resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url=jdbc:h2:mem:hu-piscinas;MODE=MySQL;DB_CLOSE_DELAY=-1\n");
        Files.copy(Path.of("src/main/resources/sqlScripts/reset.sql"),
                resources.resolve("sqlScripts/reset.sql"));
        try (var files = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path source : files.filter(path -> path.toString().endsWith(".properties")).toList()) {
                Files.copy(source, resources.resolve("queries").resolve(source.getFileName()));
            }
        }
    }

    private void runApplication(Path directory, String scenario) throws Exception {
        String classpath = java.util.Arrays.stream(
                        System.getProperty("surefire.test.class.path",
                                        System.getProperty("java.class.path"))
                                .split(java.io.File.pathSeparator))
                .map(path -> Path.of(path).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(java.io.File.pathSeparator));
        Path output = directory.resolve("output.txt");
        Process process = new ProcessBuilder(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Djava.awt.headless=true",
                "-cp", classpath,
                TestPoolWaterMonitoring.class.getName(),
                scenario)
                .directory(directory.toFile())
                .redirectErrorStream(true)
                .redirectOutput(output.toFile())
                .start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS),
                    "La prueba no ha terminado:\n" + Files.readString(output));
            assertEquals(0, process.exitValue(), Files.readString(output));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly().waitFor();
            }
        }
    }
}
