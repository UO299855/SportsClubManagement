package ips.clubmanagement.employee;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.service.employee.commands.DeleteEmployee;
import ips.clubmanagement.model.service.employee.commands.ModificateEmployee;
import ips.clubmanagement.model.service.employee.commands.ModificateSchedule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.DayOfWeek;
import java.time.LocalTime;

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
        assertTrue(error.getMessage().contains("El equipo se quedaría sin personal"));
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
}
