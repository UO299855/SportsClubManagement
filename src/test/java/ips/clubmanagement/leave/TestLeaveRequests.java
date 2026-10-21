package ips.clubmanagement.leave;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.LeaveRequest;
import ips.clubmanagement.model.entity.LeaveStatus;
import ips.clubmanagement.model.entity.LeaveType;
import ips.clubmanagement.model.service.leave_request.CreateLeaveRequestResult;
import ips.clubmanagement.model.service.leave_request.commands.CreateLeaveRequest;
import ips.clubmanagement.model.service.leave_request.commands.FindAllPendingLeaveRequests;
import ips.clubmanagement.model.service.leave_request.commands.FindLeaveRequestsByEmployee;
import ips.clubmanagement.model.service.leave_request.commands.FindPendingLeaveRequestsByTeam;
import ips.clubmanagement.model.service.leave_request.commands.UpdateLeaveRequestStatus;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * HU: como empleado del club quiero solicitar permisos y vacaciones.
 *
 * <p>Se comprueban los límites anuales (22 días hábiles de vacaciones y 11 de asuntos
 * propios), el solapamiento de solicitudes, la cobertura del equipo y la revalidación
 * del resto de solicitudes del equipo cuando el administrador acepta una.</p>
 */
class TestLeaveRequests {

    /**
     * Las vacaciones y los permisos se renuevan el 31 de enero: el periodo de cómputo
     * comienza el 1 de febrero.
     */
    private static final LocalDate PERIOD_START = periodStart(LocalDate.now());
    private static final LocalDate BASE =
            PERIOD_START.plusMonths(5).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    private Connection conn;

    @BeforeEach
    void prepareDatabase() throws Exception {
        conn = DriverManager.getConnection(
                "jdbc:h2:mem:leave-" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        try (var reader = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reader);
        }

        sql("INSERT INTO team(id,name) VALUES(1,'Mantenimiento'),(2,'Recepción')");
        sql("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days,team_id) VALUES "
                + "(1,'Ana','EMPLOYEE',TRUE,22,11,1),"
                + "(2,'Luis','EMPLOYEE',TRUE,22,11,1),"
                + "(3,'Marta','EMPLOYEE',TRUE,22,11,1),"
                + "(4,'Admin','ADMIN',TRUE,22,11,1),"
                + "(5,'Otro equipo','EMPLOYEE',TRUE,22,11,2),"
                + "(6,'Sin equipo','EMPLOYEE',TRUE,22,11,NULL),"
                + "(7,'Inactivo','EMPLOYEE',FALSE,22,11,1),"
                + "(8,'Temporal','EMPLOYEE',TRUE,2,11,2)");
        sql("INSERT INTO facility(id,name,type,team_id) VALUES(1,'Piscina','POOL',1)");

        // El equipo 1 queda cubierto de 8:00 a 20:00 entre Luis y Marta:
        // Ana y Luis trabajan de 8:00 a 16:00 y Marta de 12:00 a 20:00.
        insertSchedule(1, LocalTime.of(8, 0));
        insertSchedule(2, LocalTime.of(8, 0));
        insertSchedule(3, LocalTime.of(12, 0));
        insertSchedule(5, LocalTime.of(8, 0));
        insertSchedule(6, LocalTime.of(8, 0));
        insertSchedule(8, LocalTime.of(8, 0));
    }

    @AfterEach
    void closeDatabase() throws Exception {
        if (conn != null) {
            conn.close();
        }
    }

    // ------------------------------------------------------------------------------------
    // Alta de la solicitud y cobertura del equipo
    // ------------------------------------------------------------------------------------

    @Test
    void creaLaSolicitudPendienteCuandoElEquipoQuedaCubierto() throws Exception {
        CreateLeaveRequestResult result =
                new CreateLeaveRequest(1, BASE, BASE.plusDays(1), LeaveType.VACATION).execute(conn);

        assertTrue(result.getRequestId() > 0);
        assertEquals("PENDING", result.getStatus());

        Object[] row = single(
                "SELECT employee_id, start_date, end_date, type, status FROM leave_request WHERE id=?",
                result.getRequestId());
        assertEquals(1, number(row[0]));
        assertEquals(BASE, ((Date) row[1]).toLocalDate());
        assertEquals(BASE.plusDays(1), ((Date) row[2]).toLocalDate());
        assertEquals("VACATION", row[3]);
        assertEquals("PENDING", row[4]);
    }

    @ParameterizedTest(name = "rechaza la solicitud si {0}")
    @ValueSource(strings = {"inactivo", "deBaja", "sinJornada", "soloCubrenHastaLas16"})
    void rechazaLaSolicitudSiNadieDelEquipoPermaneceDisponible(String scenario) throws Exception {
        switch (scenario) {
            case "inactivo" -> sql("UPDATE employee SET is_active=FALSE WHERE id=3");
            case "deBaja" -> insertLeave(3, BASE, BASE, LeaveType.VACATION, LeaveStatus.APPROVED);
            case "sinJornada" -> sql("DELETE FROM schedule WHERE employee_id=3");
            case "soloCubrenHastaLas16" -> updateScheduleStart(3, LocalTime.of(8, 0));
            default -> fail("Escenario desconocido: " + scenario);
        }

        CreateLeaveRequestResult result =
                new CreateLeaveRequest(1, BASE, BASE, LeaveType.VACATION).execute(conn);

        assertEquals("REJECTED", result.getStatus());
        assertEquals(1L, value("SELECT COUNT(*) FROM leave_request WHERE employee_id=1"));
        assertEquals("REJECTED", value("SELECT status FROM leave_request WHERE employee_id=1"));
    }

    @Test
    void noCompruebaLaCoberturaSiElEquipoNoTieneInstalaciones() throws Exception {
        CreateLeaveRequestResult result =
                new CreateLeaveRequest(5, BASE, BASE, LeaveType.VACATION).execute(conn);
        assertEquals("PENDING", result.getStatus());
    }

    @Test
    void noCompruebaLaCoberturaSiElEmpleadoNoTieneEquipo() throws Exception {
        CreateLeaveRequestResult result =
                new CreateLeaveRequest(6, BASE, BASE, LeaveType.VACATION).execute(conn);
        assertEquals("PENDING", result.getStatus());
    }

    // ------------------------------------------------------------------------------------
    // Solapamiento de ausencias
    // ------------------------------------------------------------------------------------

    @Test
    void rechazaSolicitudesQueSeSolapanConUnaAusenciaAprobada() throws Exception {
        insertLeave(1, BASE, BASE, LeaveType.VACATION, LeaveStatus.APPROVED);

        CreateLeaveRequestResult overlap =
                new CreateLeaveRequest(1, BASE, BASE.plusDays(1), LeaveType.VACATION).execute(conn);
        assertEquals("REJECTED", overlap.getStatus());

        CreateLeaveRequestResult adjacent =
                new CreateLeaveRequest(1, BASE.plusDays(1), BASE.plusDays(2), LeaveType.VACATION)
                        .execute(conn);
        assertEquals("PENDING", adjacent.getStatus());

        assertEquals(3L, value("SELECT COUNT(*) FROM leave_request WHERE employee_id=1"));
    }

    @Test
    void unaSolicitudRechazadaNoBloqueaElMismoPeriodo() throws Exception {
        insertLeave(1, BASE, BASE, LeaveType.VACATION, LeaveStatus.REJECTED);

        CreateLeaveRequestResult result =
                new CreateLeaveRequest(1, BASE, BASE, LeaveType.VACATION).execute(conn);

        assertEquals("PENDING", result.getStatus());
    }

    // ------------------------------------------------------------------------------------
    // Límites anuales
    // ------------------------------------------------------------------------------------

    @Test
    void noSePuedenSuperarLos22DiasHabilesDeVacaciones() throws Exception {
        // Tres semanas completas de lunes a sábado: 18 días hábiles ya aprobados.
        insertLeave(1, BASE, BASE.plusDays(19), LeaveType.VACATION, LeaveStatus.APPROVED);

        CreateLeaveRequestResult upToLimit =
                new CreateLeaveRequest(1, BASE.plusWeeks(3), BASE.plusWeeks(3).plusDays(3),
                        LeaveType.VACATION).execute(conn);
        assertEquals("PENDING", upToLimit.getStatus());

        CreateLeaveRequestResult aboveLimit =
                new CreateLeaveRequest(1, BASE.plusWeeks(4), BASE.plusWeeks(4).plusDays(4),
                        LeaveType.VACATION).execute(conn);
        assertEquals("REJECTED", aboveLimit.getStatus());
    }

    @Test
    void losPermisosPersonalesTienenUnLimitePropioDe11Dias() throws Exception {
        // Lunes a sábado de la primera semana (6) y de lunes a jueves de la segunda (4).
        insertLeave(1, BASE, BASE.plusDays(10), LeaveType.PERSONAL_LEAVE, LeaveStatus.APPROVED);

        CreateLeaveRequestResult upToLimit =
                new CreateLeaveRequest(1, BASE.plusWeeks(2), BASE.plusWeeks(2),
                        LeaveType.PERSONAL_LEAVE).execute(conn);
        assertEquals("PENDING", upToLimit.getStatus());

        CreateLeaveRequestResult aboveLimit =
                new CreateLeaveRequest(1, BASE.plusWeeks(3), BASE.plusWeeks(3).plusDays(1),
                        LeaveType.PERSONAL_LEAVE).execute(conn);
        assertEquals("REJECTED", aboveLimit.getStatus());

        // Las vacaciones se computan aparte de los permisos.
        CreateLeaveRequestResult vacation =
                new CreateLeaveRequest(1, BASE.plusWeeks(4), BASE.plusWeeks(4).plusDays(1),
                        LeaveType.VACATION).execute(conn);
        assertEquals("PENDING", vacation.getStatus());
    }

    @Test
    void losDiasSeRenuevanTrasEl31DeEnero() throws Exception {
        LocalDate previousPeriodBase = firstMondayOnOrAfter(PERIOD_START.minusYears(1).plusMonths(5));
        // 22 días hábiles agotados en el periodo anterior.
        insertLeave(1, previousPeriodBase, previousPeriodBase.plusDays(24),
                LeaveType.VACATION, LeaveStatus.APPROVED);

        // El nuevo periodo vuelve a disponer de 22 días.
        CreateLeaveRequestResult result =
                new CreateLeaveRequest(1, BASE, BASE.plusDays(24), LeaveType.VACATION).execute(conn);

        assertEquals("PENDING", result.getStatus());
    }

    @Test
    void cadaEmpleadoTieneSuPropioLimiteDeDias() throws Exception {
        CreateLeaveRequestResult aboveLimit =
                new CreateLeaveRequest(8, BASE.plusWeeks(2), BASE.plusWeeks(2).plusDays(2),
                        LeaveType.VACATION).execute(conn);
        assertEquals("REJECTED", aboveLimit.getStatus());

        CreateLeaveRequestResult upToLimit =
                new CreateLeaveRequest(8, BASE.plusWeeks(3), BASE.plusWeeks(3).plusDays(1),
                        LeaveType.VACATION).execute(conn);
        assertEquals("PENDING", upToLimit.getStatus());
    }

    @Test
    void rechazaPeriodosSinDiasDeTrabajoDelEmpleado() throws Exception {
        LocalDate sunday = BASE.plusDays(6);

        CreateLeaveRequestResult result =
                new CreateLeaveRequest(1, sunday, sunday, LeaveType.VACATION).execute(conn);

        assertEquals("REJECTED", result.getStatus());
    }

    // ------------------------------------------------------------------------------------
    // Aceptación y revalidación del resto de solicitudes del equipo
    // ------------------------------------------------------------------------------------

    @Test
    void alAceptarUnaSolicitudSeRevalidanLasPendientesDelEquipo() throws Exception {
        int first = request(1, BASE);
        int samePeriod = request(2, BASE);
        int otherPeriod = request(2, BASE.plusWeeks(3));
        int otherTeam = request(5, BASE);

        new UpdateLeaveRequestStatus(first, LeaveStatus.APPROVED).execute(conn);

        assertEquals("APPROVED", statusOf(first));
        // Luis tampoco puede ausentarse a la vez: solo quedaría Marta (12:00-20:00).
        assertEquals("REJECTED", statusOf(samePeriod));
        // En otra fecha el equipo sigue cubierto, por lo que se mantiene pendiente.
        assertEquals("PENDING", statusOf(otherPeriod));
        // La revalidación solo afecta al equipo de la solicitud aceptada.
        assertEquals("PENDING", statusOf(otherTeam));
    }

    @Test
    void soloSePuedenModificarSolicitudesPendientes() throws Exception {
        int request = request(1, BASE);

        new UpdateLeaveRequestStatus(request, LeaveStatus.REJECTED).execute(conn);
        assertEquals("REJECTED", statusOf(request));
        assertThrows(BusinessException.class,
                () -> new UpdateLeaveRequestStatus(request, LeaveStatus.APPROVED).execute(conn));

        assertThrows(BusinessException.class,
                () -> new UpdateLeaveRequestStatus(0, LeaveStatus.APPROVED).execute(conn));
        assertThrows(BusinessException.class,
                () -> new UpdateLeaveRequestStatus(999, LeaveStatus.APPROVED).execute(conn));
        assertThrows(BusinessException.class,
                () -> new UpdateLeaveRequestStatus(request, null).execute(conn));
        assertThrows(BusinessException.class,
                () -> new UpdateLeaveRequestStatus(request, LeaveStatus.PENDING).execute(conn));
    }

    // ------------------------------------------------------------------------------------
    // Consultas
    // ------------------------------------------------------------------------------------

    @Test
    void consultaSolicitudesPorEmpleadoPorEquipoYGlobales() throws Exception {
        int ana = request(1, BASE);
        int luis = request(2, BASE.plusWeeks(2));
        insertLeave(3, BASE.plusWeeks(4), BASE.plusWeeks(4), LeaveType.VACATION, LeaveStatus.APPROVED);
        int otherTeam = request(5, BASE);

        List<LeaveRequest> mine = new FindLeaveRequestsByEmployee(1).execute(conn);
        assertEquals(1, mine.size());
        assertEquals(Integer.valueOf(ana), mine.get(0).getId());
        assertEquals(LeaveStatus.PENDING, mine.get(0).getStatus());
        assertEquals("Ana", mine.get(0).getEmployee().getName());

        List<LeaveRequest> team = new FindPendingLeaveRequestsByTeam(1).execute(conn);
        assertEquals(List.of(ana, luis), team.stream().map(LeaveRequest::getId).toList());

        List<LeaveRequest> otherTeamPending = new FindPendingLeaveRequestsByTeam(2).execute(conn);
        assertEquals(1, otherTeamPending.size());
        assertEquals(Integer.valueOf(otherTeam), otherTeamPending.get(0).getId());
        assertEquals("Otro equipo", otherTeamPending.get(0).getEmployee().getName());

        List<LeaveRequest> all = new FindAllPendingLeaveRequests().execute(conn);
        assertEquals(3, all.size());
        assertTrue(all.stream().anyMatch(request -> request.getId().equals(otherTeam)));
        assertTrue(all.stream().allMatch(request -> request.getStatus() == LeaveStatus.PENDING));
    }

    // ------------------------------------------------------------------------------------
    // Validaciones de entrada
    // ------------------------------------------------------------------------------------

    @ParameterizedTest(name = "rechaza {0}")
    @ValueSource(strings = {"identificadorCero", "identificadorNegativo", "sinInicio", "sinFin",
            "finAnteriorAlInicio", "sinTipo"})
    void rechazaParametrosInvalidosSinGuardarNada(String scenario) throws Exception {
        org.junit.jupiter.api.function.Executable creation = switch (scenario) {
            case "identificadorCero" ->
                    () -> new CreateLeaveRequest(0, BASE, BASE, LeaveType.VACATION);
            case "identificadorNegativo" ->
                    () -> new CreateLeaveRequest(-1, BASE, BASE, LeaveType.VACATION);
            case "sinInicio" ->
                    () -> new CreateLeaveRequest(1, null, BASE, LeaveType.VACATION);
            case "sinFin" ->
                    () -> new CreateLeaveRequest(1, BASE, null, LeaveType.VACATION);
            case "finAnteriorAlInicio" ->
                    () -> new CreateLeaveRequest(1, BASE, BASE.minusDays(1), LeaveType.VACATION);
            case "sinTipo" ->
                    () -> new CreateLeaveRequest(1, BASE, BASE, null);
            default -> throw new IllegalArgumentException(scenario);
        };

        assertThrows(IllegalArgumentException.class, creation);
        assertEquals(0L, value("SELECT COUNT(*) FROM leave_request"));
    }

    @Test
    void rechazaEmpleadosInexistentesOInactivos() throws Exception {
        assertThrows(BusinessException.class,
                () -> new CreateLeaveRequest(999, BASE, BASE, LeaveType.VACATION).execute(conn));
        assertThrows(BusinessException.class,
                () -> new CreateLeaveRequest(7, BASE, BASE, LeaveType.VACATION).execute(conn));

        assertEquals(0L, value("SELECT COUNT(*) FROM leave_request"));
    }

    // ------------------------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------------------------

    private int request(int employeeId, LocalDate date) throws Exception {
        return new CreateLeaveRequest(employeeId, date, date, LeaveType.VACATION)
                .execute(conn)
                .getRequestId();
    }

    private static LocalDate periodStart(LocalDate date) {
        int year = date.getMonthValue() >= 2 ? date.getYear() : date.getYear() - 1;
        return LocalDate.of(year, 2, 1);
    }

    private static LocalDate firstMondayOnOrAfter(LocalDate date) {
        return date.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));
    }

    private void insertSchedule(int employeeId, LocalTime start) throws SQLException {
        sql("INSERT INTO schedule(employee_id,start_date,end_date,shift_type,monday_start,tuesday_start,"
                        + "wednesday_start,thursday_start,friday_start,saturday_start) "
                        + "VALUES(?,?,?,'FULL_TIME',?,?,?,?,?,?)",
                employeeId, LocalDate.of(2020, 1, 1), LocalDate.of(2035, 12, 31),
                start, start, start, start, start, start);
    }

    private void updateScheduleStart(int employeeId, LocalTime start) throws SQLException {
        sql("UPDATE schedule SET monday_start=?,tuesday_start=?,wednesday_start=?,thursday_start=?,"
                        + "friday_start=?,saturday_start=? WHERE employee_id=?",
                start, start, start, start, start, start, employeeId);
    }

    private void insertLeave(
            int employeeId, LocalDate from, LocalDate to, LeaveType type, LeaveStatus status)
            throws SQLException {
        sql("INSERT INTO leave_request(employee_id,start_date,end_date,type,status) "
                + "VALUES(?,?,?,?,?)", employeeId, from, to, type.name(), status.name());
    }

    private String statusOf(int requestId) throws SQLException {
        return (String) value("SELECT status FROM leave_request WHERE id=" + requestId);
    }

    private void sql(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private Object value(String query) throws SQLException {
        return single(query)[0];
    }

    private Object[] single(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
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
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }
}
