package ips.clubmanagement.employee;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.*;
import ips.clubmanagement.model.service.employee.commands.AddEmployee;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** HU: crear un empleado añadiéndole una jornada laboral. */
class TestHU34900 extends EmployeeTestDatabase {
    @ParameterizedTest
    @ValueSource(strings = {"FULL_TIME", "HALF_TIME"})
    void creaEmpleadoConJornada(String shift) throws Exception {
        schedule.setShiftType(ShiftType.valueOf(shift));
        new AddEmployee(employee, schedule).execute(conn);

        assertEquals("Nuevo empleado", value("SELECT name FROM employee"));
        assertEquals(true, value("SELECT is_active FROM employee"));
        assertEquals(22, value("SELECT vacation_days FROM employee"));
        assertEquals(11, value("SELECT personal_leave_days FROM employee"));
        assertEquals(shift, value("SELECT shift_type FROM schedule"));
        assertEquals(value("SELECT id FROM employee"), value("SELECT employee_id FROM schedule"));
        assertEquals(start, ((java.sql.Date) value("SELECT start_date FROM schedule")).toLocalDate());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sinEmpleado", "nombreNulo", "nombreVacio", "sinRol", "vacacionesNegativas", "permisosNegativos"})
    void rechazaDatosPersonalesInvalidos(String scenario) throws Exception {
        switch (scenario) {
            case "sinEmpleado" -> employee = null;
            case "nombreNulo" -> employee.setName(null);
            case "nombreVacio" -> employee.setName(" \t ");
            case "sinRol" -> employee.setRole(null);
            case "vacacionesNegativas" -> employee.setVacationDays(-1);
            case "permisosNegativos" -> employee.setPersonalLeaveDays(-1);
            default -> fail(scenario);
        }
        assertThrows(BusinessException.class, () -> new AddEmployee(employee, schedule).execute(conn));
        assertEquals(0L, value("SELECT COUNT(*) FROM employee"));
        assertEquals(0L, value("SELECT COUNT(*) FROM schedule"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sinJornada", "menosDeUnaSemana", "cuatroDias", "domingo", "fueraDeHorario",
            "sinTipo", "sinFechaInicio", "sinFechaFin", "fechasInvertidas", "seisDias", "despuesDelCierre", "horaConMinutos"})
    void rechazaJornadaInvalidaSinCrearEmpleado(String scenario) throws Exception {
        switch (scenario) {
            case "sinJornada" -> schedule = null;
            case "menosDeUnaSemana" -> schedule.setEndDate(start.plusDays(5));
            case "cuatroDias" -> schedule.setStartTime(DayOfWeek.MONDAY, null);
            case "domingo" -> {
                schedule.setStartTime(DayOfWeek.MONDAY, null);
                schedule.setStartTime(DayOfWeek.SUNDAY, Schedule.OPENING_TIME);
            }
            case "fueraDeHorario" -> schedule.setStartTime(DayOfWeek.MONDAY, Schedule.OPENING_TIME.minusHours(1));
            case "sinTipo" -> schedule.setShiftType(null);
            case "sinFechaInicio" -> schedule.setStartDate(null);
            case "sinFechaFin" -> schedule.setEndDate(null);
            case "fechasInvertidas" -> schedule.setEndDate(start.minusDays(1));
            case "seisDias" -> schedule.setStartTime(DayOfWeek.SATURDAY, Schedule.OPENING_TIME);
            case "despuesDelCierre" -> schedule.setStartTime(DayOfWeek.MONDAY,
                    Schedule.CLOSING_TIME.minusHours(schedule.getShiftType().durationHours).plusHours(1));
            case "horaConMinutos" -> schedule.setStartTime(DayOfWeek.MONDAY, Schedule.OPENING_TIME.plusMinutes(30));
            default -> fail(scenario);
        }
        assertThrows(BusinessException.class, () -> new AddEmployee(employee, schedule).execute(conn));
        assertEquals(0L, value("SELECT COUNT(*) FROM employee"));
        assertEquals(0L, value("SELECT COUNT(*) FROM schedule"));
    }
}

/** Preparación compartida por las dos historias; cada prueba usa su propia base en memoria. */
abstract class EmployeeTestDatabase {
    protected Connection conn;
    protected Employee employee;
    protected Schedule schedule;
    protected LocalDate start = LocalDate.now().plusWeeks(1).with(DayOfWeek.MONDAY);
    protected LocalDate end = start.plusWeeks(4).minusDays(1);

    @BeforeEach
    void prepareDatabase() throws Exception {
        conn = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL");
        try (var reader = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"))) {
            RunScript.execute(conn, reader);
        }
        employee = new Employee();
        employee.setName("  Nuevo empleado  ");
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);
        employee.setVacationDays(22);
        employee.setPersonalLeaveDays(11);
        schedule = new Schedule();
        schedule.setEmployee(employee);
        schedule.setStartDate(start);
        schedule.setEndDate(end);
        schedule.setShiftType(ShiftType.FULL_TIME);
        for (int day = 1; day <= 5; day++) schedule.setStartTime(DayOfWeek.of(day), Schedule.OPENING_TIME);
    }

    @AfterEach
    void closeDatabase() throws Exception {
        if (conn != null) conn.close();
    }

    protected void sql(String query, Object... values) throws Exception {
        try (var statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) statement.setObject(i + 1, values[i]);
            statement.executeUpdate();
        }
    }

    protected Object value(String query) throws Exception {
        try (var statement = conn.createStatement(); var result = statement.executeQuery(query)) {
            assertTrue(result.next());
            return result.getObject(1);
        }
    }
}
