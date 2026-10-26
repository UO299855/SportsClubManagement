package ips.clubmanagement.employee;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.service.employee.impl.EmployeeServiceImpl;
import ips.clubmanagement.model.service.employee.commands.DeleteEmployee;
import ips.clubmanagement.model.service.employee.commands.ModificateEmployee;
import ips.clubmanagement.model.service.employee.commands.ModificateSchedule;
import ips.clubmanagement.ui.admin.employee.ModifyEmployeeAndSchedulesPanel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** HU: editar los datos o jornadas y desactivar empleados sin dejar al equipo sin personal. */
class TestHU34902 extends EmployeeTestDatabase {
    @BeforeEach
    void prepareTeam() throws Exception {
        sql("INSERT INTO team(id,name) VALUES(1,'Equipo')");
        for (int id = 1; id <= 5; id++) {
            sql("INSERT INTO employee(id,name,role,is_active,team_id) VALUES(?,?,'EMPLOYEE',TRUE,1)",
                    id, "Empleado " + id);
            boolean saturday = id >= 4;
            LocalTime time = id == 3 || id == 5 ? LocalTime.of(12, 0) : Schedule.OPENING_TIME;
            sql("INSERT INTO schedule(id,employee_id,start_date,end_date,shift_type,monday_start,"
                            + "tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start) "
                            + "VALUES(?,?,?,?,'FULL_TIME',?,?,?,?,?,?)", id, id, start, end,
                    saturday ? null : time, time, time, time, time, saturday ? time : null);
        }
        employee.setId(1);
        schedule.setId(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"eliminar", "cambiarRol", "eliminarConOtroInactivo", "cambiarRolConOtroInactivo"})
    void protegeAlUltimoAdministradorActivo(String scenario) throws Exception {
        sql("UPDATE employee SET role='ADMIN' WHERE id=1");
        if (scenario.endsWith("ConOtroInactivo")) {
            sql("UPDATE employee SET role='ADMIN',is_active=FALSE WHERE id=2");
        }
        // Se comprueba el rol guardado, aunque el objeto recibido indique EMPLOYEE.
        employee.setName("No debe guardarse");
        BusinessException error = assertThrows(BusinessException.class, () -> {
            if (scenario.startsWith("eliminar")) new DeleteEmployee(employee).execute(conn);
            else new ModificateEmployee(employee).execute(conn);
        });
        assertTrue(error.getMessage().contains("último administrador activo"));
        assertEquals("ADMIN", value("SELECT role FROM employee WHERE id=1"));
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=1"));
        assertEquals("Empleado 1", value("SELECT name FROM employee WHERE id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"eliminar", "cambiarRol"})
    void permiteRetirarAdministradorSiQuedaOtroActivo(String operation) throws Exception {
        sql("UPDATE employee SET role='ADMIN' WHERE id IN (1,2)");
        if (operation.equals("eliminar")) {
            new DeleteEmployee(employee).execute(conn);
            assertEquals(false, value("SELECT is_active FROM employee WHERE id=1"));
        } else {
            new ModificateEmployee(employee).execute(conn);
            assertEquals("EMPLOYEE", value("SELECT role FROM employee WHERE id=1"));
        }
        assertEquals("ADMIN", value("SELECT role FROM employee WHERE id=2"));
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=2"));
    }

    @Test
    void permiteEditarDatosDelUltimoAdministradorSinCambiarSuRol() throws Exception {
        sql("UPDATE employee SET role='ADMIN' WHERE id=1");
        employee.setRole(Role.ADMIN);
        employee.setName("Administrador actualizado");
        new ModificateEmployee(employee).execute(conn);
        assertEquals("Administrador actualizado", value("SELECT name FROM employee WHERE id=1"));
        assertEquals("ADMIN", value("SELECT role FROM employee WHERE id=1"));
    }

    @Test
    void editaDatosPersonalesConservandoEquipoEstadoYJornada() throws Exception {
        employee.setName("  Actualizado  ");
        employee.setVacationDays(15);
        employee.setPersonalLeaveDays(8);
        employee.setActive(false);
        new ModificateEmployee(employee).execute(conn);

        assertEquals("Actualizado", value("SELECT name FROM employee WHERE id=1"));
        assertEquals(15, value("SELECT vacation_days FROM employee WHERE id=1"));
        assertEquals(8, value("SELECT personal_leave_days FROM employee WHERE id=1"));
        assertEquals(1, value("SELECT team_id FROM employee WHERE id=1"));
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=1"));
        assertEquals(Schedule.OPENING_TIME, ((java.sql.Time) value("SELECT monday_start FROM schedule WHERE id=1")).toLocalTime());
    }

    @Test
    void editaJornadaSiElEquipoSigueCubierto() throws Exception {
        schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
        new ModificateSchedule(schedule).execute(conn);
        assertEquals(LocalTime.of(10, 0), ((java.sql.Time) value("SELECT monday_start FROM schedule WHERE id=1")).toLocalTime());
        assertEquals(5L, value("SELECT COUNT(*) FROM schedule"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"acortar", "desplazar"})
    void rechazaCambiarVigenciaSiDejaFechasSinCobertura(String scenario) throws Exception {
        // El empleado 1 es el único que cubre las mañanas de los lunes.
        sql("DELETE FROM schedule WHERE employee_id=2");
        if (scenario.equals("acortar")) schedule.setEndDate(end.minusWeeks(1));
        else {
            schedule.setStartDate(start.plusWeeks(1));
            schedule.setEndDate(end.plusWeeks(1));
        }
        BusinessException error = assertThrows(BusinessException.class,
                () -> new ModificateSchedule(schedule).execute(conn));
        assertTrue(error.getMessage().contains("El equipo «Equipo» se quedaría sin personal"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"soloPasado", "pasadoYFuturo", "huecoDesdeHoy"})
    void compruebaCoberturaSoloDesdeHoy(String scenario) throws Exception {
        LocalDate today = LocalDate.now();
        LocalDate previousStart = today.minusWeeks(4);
        LocalDate previousEnd = scenario.equals("soloPasado") ? today.minusDays(1) : end;
        sql("UPDATE schedule SET start_date=?,end_date=? WHERE id=1", previousStart, previousEnd);
        schedule.setStartDate(previousStart);
        schedule.setEndDate(previousEnd);
        schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
        // En el pasado solo estaba la jornada 1: había huecos que ahora se ignoran.
        sql("UPDATE schedule SET start_date=? WHERE employee_id<>1", today);
        if (scenario.equals("huecoDesdeHoy")) {
            sql("DELETE FROM schedule WHERE employee_id=2");
            assertThrows(BusinessException.class, () -> new ModificateSchedule(schedule).execute(conn));
        } else {
            assertDoesNotThrow(() -> new ModificateSchedule(schedule).execute(conn));
            assertEquals(LocalTime.of(10, 0),
                    ((java.sql.Time) value("SELECT monday_start FROM schedule WHERE id=1")).toLocalTime());
        }
    }

    @Test
    void revierteDatosPersonalesYJornadaSiFallaLaCobertura(@TempDir Path directory) throws Exception {
        // El servicio real se ejecuta en otro proceso con una BD aislada, como en las HU de incidencias.
        Path resources = directory.resolve("src/main/resources");
        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.createDirectories(resources.resolve("queries"));
        Files.writeString(resources.resolve("config/db.properties"),
                "datasource.driver=org.h2.Driver\n"
                        + "datasource.url=jdbc:h2:mem:hu34902;MODE=MySQL;DB_CLOSE_DELAY=-1\n");
        Files.copy(Path.of("src/main/resources/sqlScripts/reset.sql"), resources.resolve("sqlScripts/reset.sql"));
        try (var files = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path source : files.filter(p -> p.toString().endsWith(".properties")).toList()) {
                Files.copy(source, resources.resolve("queries").resolve(source.getFileName()));
            }
        }
        String classpath = java.util.Arrays.stream(System.getProperty("surefire.test.class.path",
                        System.getProperty("java.class.path")).split(java.io.File.pathSeparator))
                .map(p -> Path.of(p).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(java.io.File.pathSeparator));
        Path output = directory.resolve("output.txt");
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", classpath, TestHU34902.class.getName())
                .directory(directory.toFile()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "La prueba de rollback no ha terminado.");
            assertEquals(0, process.exitValue(), Files.readString(output));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor();
        }
    }

    public static void main(String[] args) throws Exception {
        AppDatabase database = new AppDatabase();
        database.createDatabase(false);
        TestHU34902 test = new TestHU34902();
        try (var connection = database.getConnection()) {
            test.conn = connection;
            test.employee = new Employee();
            test.employee.setName("Actualizado");
            test.employee.setRole(Role.EMPLOYEE);
            test.employee.setVacationDays(15);
            test.employee.setPersonalLeaveDays(8);
            test.schedule = new Schedule();
            test.schedule.setEmployee(test.employee);
            test.schedule.setShiftType(ShiftType.FULL_TIME);
            test.schedule.setStartDate(test.start);
            test.schedule.setEndDate(test.end);
            for (int day = 1; day <= 5; day++) {
                test.schedule.setStartTime(DayOfWeek.of(day), Schedule.OPENING_TIME);
            }
            test.prepareTeam();
            test.sql("DELETE FROM schedule WHERE employee_id=2");
            connection.commit();
            test.schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
            BusinessException error = assertThrows(BusinessException.class,
                    () -> new EmployeeServiceImpl().modificateEmployeeAndSchedule(test.employee, test.schedule));
            assertTrue(error.getMessage().contains("El equipo «Equipo» se quedaría sin personal"));
            assertEquals("Empleado 1", test.value("SELECT name FROM employee WHERE id=1"));
            assertEquals(22, test.value("SELECT vacation_days FROM employee WHERE id=1"));
            assertEquals(11, test.value("SELECT personal_leave_days FROM employee WHERE id=1"));
            assertEquals(Schedule.OPENING_TIME,
                    ((java.sql.Time) test.value("SELECT monday_start FROM schedule WHERE id=1")).toLocalTime());
            // La nueva jornada se guarda aunque el equipo tenga huecos en esas fechas.
            test.schedule.setId(null);
            test.schedule.setStartDate(test.end.plusDays(1));
            test.schedule.setEndDate(test.end.plusDays(7));
            new EmployeeServiceImpl().modificateEmployeeAndSchedule(test.employee, test.schedule);
            assertEquals("Actualizado", test.value("SELECT name FROM employee WHERE id=1"));
            assertEquals(2L, test.value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));

            test.employee.setName("No debe guardarse");
            assertThrows(BusinessException.class,
                    () -> new EmployeeServiceImpl().modificateEmployeeAndSchedule(test.employee, test.schedule));
            assertEquals("Actualizado", test.value("SELECT name FROM employee WHERE id=1"));
            assertEquals(2L, test.value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));

        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"menosDeUnaSemana", "horaConMinutos", "solapamiento", "noExiste", "otroEmpleado", "sinId"})
    void editarJornadaAplicaLasReglasDelAltaYRechazaReferenciasInvalidas(String scenario) throws Exception {
        switch (scenario) {
            case "menosDeUnaSemana" -> schedule.setEndDate(start.plusDays(5));
            case "horaConMinutos" -> schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(9, 30));
            case "solapamiento" -> sql("INSERT INTO schedule(employee_id,start_date,end_date,shift_type) "
                    + "VALUES(1,?,?,'FULL_TIME')", end, end.plusDays(6));
            case "noExiste" -> schedule.setId(999);
            case "otroEmpleado" -> schedule.setId(2);
            case "sinId" -> schedule.setId(null);
            default -> fail(scenario);
        }
        assertThrows(BusinessException.class, () -> new ModificateSchedule(schedule).execute(conn));
        assertEquals(Schedule.OPENING_TIME, ((java.sql.Time) value("SELECT monday_start FROM schedule WHERE id=1")).toLocalTime());
    }

    @ParameterizedTest
    @ValueSource(strings = {"cubierto", "sinEquipo", "soloPasadas"})
    void desactivaConservandoLasJornadasGuardadas(String scenario) throws Exception {
        sql("INSERT INTO schedule(employee_id,start_date,end_date,shift_type) VALUES(1,?,?,'FULL_TIME')",
                start.minusYears(1), end.minusYears(1));
        if (scenario.equals("sinEquipo")) sql("UPDATE employee SET team_id=NULL WHERE id=1");
        if (scenario.equals("soloPasadas")) {
            sql("UPDATE schedule SET start_date=?,end_date=? WHERE id=1", start.minusYears(1), end.minusYears(1));
            sql("DELETE FROM schedule WHERE employee_id<>1");
        }
        new DeleteEmployee(employee).execute(conn);

        assertEquals(false, value("SELECT is_active FROM employee WHERE id=1"));
        assertEquals("Empleado 1", value("SELECT name FROM employee WHERE id=1"));
        assertEquals(2L, value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));
        assertEquals(scenario.equals("soloPasadas") ? start.minusYears(1) : start,
                ((java.sql.Date) value("SELECT start_date FROM schedule WHERE id=1")).toLocalDate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"editar:futuro", "eliminar:futuro", "editar:inactivo", "eliminar:inactivo",
            "editar:otroEquipo", "eliminar:otroEquipo"})
    void impideHuecosYNoCuentaRelevosInactivosODeOtroEquipo(String scenario) throws Exception {
        String[] parts = scenario.split(":");
        switch (parts[1]) {
            case "futuro" -> sql("UPDATE schedule SET end_date=? WHERE id=2", start.plusWeeks(2).minusDays(1));
            case "inactivo" -> sql("UPDATE employee SET is_active=FALSE WHERE id=2");
            case "otroEquipo" -> {
                sql("INSERT INTO team(id,name) VALUES(2,'Otro equipo')");
                sql("UPDATE employee SET team_id=2 WHERE id=2");
            }
            default -> fail(scenario);
        }
        schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
        BusinessException error = assertThrows(BusinessException.class, () -> {
            if (parts[0].equals("editar")) new ModificateSchedule(schedule).execute(conn);
            else new DeleteEmployee(employee).execute(conn);
        });
        assertTrue(error.getMessage().contains("El equipo «Equipo» se quedaría sin personal"));
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"inicio", "intermedio", "cierre", "diaCompleto"})
    void avisoIndicaEquipoYElIntervaloSinPersonal(String scenario) throws Exception {
        sql("UPDATE schedule SET monday_start=NULL WHERE employee_id<>1");
        String interval;
        switch (scenario) {
            case "inicio" -> {
                sql("UPDATE schedule SET monday_start='10:00:00' WHERE id=2");
                interval = "de 08:00 a 10:00";
            }
            case "intermedio" -> {
                sql("UPDATE schedule SET monday_start='08:00:00',shift_type='HALF_TIME' WHERE id=2");
                sql("UPDATE schedule SET monday_start='14:00:00',shift_type='HALF_TIME' WHERE id=3");
                interval = "de 12:00 a 14:00";
            }
            case "cierre" -> {
                sql("UPDATE schedule SET monday_start='08:00:00' WHERE id=2");
                interval = "de 16:00 a 20:00";
            }
            case "diaCompleto" -> interval = "de 08:00 a 20:00";
            default -> throw new IllegalArgumentException(scenario);
        }
        BusinessException error = assertThrows(BusinessException.class,
                () -> new DeleteEmployee(employee).execute(conn));
        assertTrue(error.getMessage().contains("El equipo «Equipo» se quedaría sin personal"));
        assertTrue(error.getMessage().contains(start.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
        assertTrue(error.getMessage().contains("lunes"));
        assertTrue(error.getMessage().contains(interval), error.getMessage());
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"editar:VACATION:APPROVED", "editar:PERSONAL_LEAVE:APPROVED",
            "eliminar:VACATION:APPROVED", "eliminar:PERSONAL_LEAVE:APPROVED",
            "editar:VACATION:PENDING", "editar:PERSONAL_LEAVE:PENDING",
            "eliminar:VACATION:PENDING", "eliminar:PERSONAL_LEAVE:PENDING"})
    void tieneEnCuentaVacacionesYPermisosDelRelevo(String scenario) throws Exception {
        String[] parts = scenario.split(":");
        sql("INSERT INTO leave_request(employee_id,start_date,end_date,type,status) VALUES(2,?,?,?,?)",
                start.plusWeeks(2), start.plusWeeks(2), parts[1], parts[2]);
        schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
        org.junit.jupiter.api.function.Executable operation = () -> {
            if (parts[0].equals("editar")) new ModificateSchedule(schedule).execute(conn);
            else new DeleteEmployee(employee).execute(conn);
        };
        if (parts[2].equals("APPROVED")) assertThrows(BusinessException.class, operation);
        else assertDoesNotThrow(operation);
        assertEquals(22, value("SELECT vacation_days FROM employee WHERE id=1"));
        assertEquals(11, value("SELECT personal_leave_days FROM employee WHERE id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"editar:noExiste", "eliminar:noExiste", "editar:sinId", "eliminar:sinId"})
    void rechazaEmpleadosSinIdentificadorOInexistentes(String scenario) throws Exception {
        employee.setId(scenario.endsWith("sinId") ? null : 999);
        assertThrows(BusinessException.class, () -> {
            if (scenario.startsWith("editar")) new ModificateEmployee(employee).execute(conn);
            else new DeleteEmployee(employee).execute(conn);
        });
        assertEquals("Empleado 1", value("SELECT name FROM employee WHERE id=1"));
        assertEquals(true, value("SELECT is_active FROM employee WHERE id=1"));
    }

    @Test
    void permiteVigenciasConsecutivasSinSolapamiento() throws Exception {
        sql("INSERT INTO schedule(employee_id,start_date,end_date,shift_type) VALUES(1,?,?,'FULL_TIME')",
                end.plusDays(1), end.plusDays(7));
        new ModificateSchedule(schedule).execute(conn);
        assertEquals(2L, value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sinJornadas", "consecutiva", "conEquipo"})
    void creaNuevaJornadaConservandoLasAnteriores(String scenario) throws Exception {
        schedule.setId(null);
        if (scenario.equals("sinJornadas")) {
            sql("DELETE FROM schedule WHERE employee_id=1");
        } else {
            sql("UPDATE schedule SET end_date=? WHERE employee_id=1", start.minusDays(1));
            sql("UPDATE schedule SET start_date=? WHERE employee_id=1", start.minusWeeks(4));
        }
        if (!scenario.equals("conEquipo")) sql("UPDATE employee SET team_id=NULL WHERE id=1");
        new ModificateSchedule(schedule).execute(conn);

        assertEquals(scenario.equals("sinJornadas") ? 1L : 2L,
                value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));
        assertEquals(start, ((java.sql.Date) value(
                "SELECT start_date FROM schedule WHERE employee_id=1 ORDER BY id DESC LIMIT 1")).toLocalDate());
        if (!scenario.equals("sinJornadas")) {
            assertEquals(start.minusDays(1),
                    ((java.sql.Date) value("SELECT end_date FROM schedule WHERE id=1")).toLocalDate());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"igual", "inicio", "fin", "contenida", "contiene"})
    void rechazaNuevaJornadaSolapadaSinInsertarla(String scenario) throws Exception {
        schedule.setId(null);
        switch (scenario) {
            case "inicio" -> {
                schedule.setStartDate(start.minusDays(6));
                schedule.setEndDate(start);
            }
            case "fin" -> {
                schedule.setStartDate(end);
                schedule.setEndDate(end.plusDays(6));
            }
            case "contenida" -> {
                schedule.setStartDate(start.plusDays(1));
                schedule.setEndDate(end.minusDays(1));
            }
            case "contiene" -> {
                schedule.setStartDate(start.minusDays(1));
                schedule.setEndDate(end.plusDays(1));
            }
        }
        BusinessException error = assertThrows(BusinessException.class,
                () -> new ModificateSchedule(schedule).execute(conn));
        assertTrue(error.getMessage().contains("coincide con otra jornada"));
        assertEquals(1L, value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"VACATION", "PERSONAL_LEAVE"})
    void nuevaJornadaPermiteHuecosConAusencias(String type) throws Exception {
        schedule.setId(null);
        sql("DELETE FROM schedule WHERE employee_id IN (1,2)");
        sql("INSERT INTO leave_request(employee_id,start_date,end_date,type,status) VALUES(1,?,?,?,'APPROVED')",
                start, start, type);
        assertDoesNotThrow(() -> new ModificateSchedule(schedule).execute(conn));
        assertEquals(1L, value("SELECT COUNT(*) FROM schedule WHERE employee_id=1"));
    }

    @Test
    void selectorPermiteNuevaJornadaYRestableceElFormulario() throws Exception {
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            var panel = new ModifyEmployeeAndSchedulesPanel(
                    new ips.clubmanagement.ui.contract.ParentScreen() {
                        public void backToParent() {}
                        public void registerScreen(ips.clubmanagement.ui.contract.AbstractReturnScreen screen) {}
                    });
            employee.setName("Empleado 1");
            panel.setEmployees(java.util.List.of(employee));
            javax.swing.JComboBox<?> employees = panelField(panel, "employeeComboBox");
            employees.setSelectedIndex(0);
            panel.setSchedules(java.util.List.of(schedule));
            javax.swing.JComboBox<?> schedules = panelField(panel, "scheduleComboBox");
            assertEquals(2, schedules.getItemCount());
            schedules.setSelectedIndex(1);
            assertNull(((Schedule) schedules.getSelectedItem()).getId());
            com.github.lgooddatepicker.components.DatePicker startPicker = panelField(panel, "startDatePicker");
            javax.swing.JButton save = panelField(panel, "saveButton");
            assertTrue(startPicker.isEnabled());
            assertNull(startPicker.getDate());
            assertFalse(save.isEnabled());
            startPicker.setDate(start);
            assertTrue(save.isEnabled());
            javax.swing.JButton reset = panelField(panel, "resetScheduleButton");
            reset.doClick();
            assertNull(startPicker.getDate());
            assertFalse(save.isEnabled());
            schedules.setSelectedIndex(0);
            assertEquals(start, startPicker.getDate());
            panel.setSchedules(java.util.List.of());
            assertEquals(1, schedules.getItemCount());
        });
    }

    @SuppressWarnings("unchecked")
    private <T> T panelField(Object panel, String name) {
        try {
            var field = panel.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(panel);
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
