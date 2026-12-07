package clubmanagement.auth;

import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Role;
import clubmanagement.model.entity.Schedule;
import clubmanagement.model.entity.ShiftType;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.auth.PasswordHasher;
import clubmanagement.model.service.auth.commands.Authenticate;
import clubmanagement.model.service.employee.commands.AddEmployee;
import clubmanagement.model.service.employee.commands.UpdateEmployeeCredentials;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationTest {

    private Connection conn;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        runScript("reset.sql");
        conn.setAutoCommit(false);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null) {
            conn.rollback();
            conn.close();
        }
    }

    @Test
    void hashYVerificacionDeContrasenas() {
        String stored = PasswordHasher.hash("demo1234");
        assertNotEquals("demo1234", stored);
        assertTrue(PasswordHasher.verify("demo1234", stored));
        assertFalse(PasswordHasher.verify("otra", stored));
        assertFalse(PasswordHasher.verify("demo1234", "no-es-un-hash"));
        assertFalse(PasswordHasher.verify(null, stored));
    }

    @Test
    void normalizaYValidaUsuariosYContrasenas() {
        assertEquals("ana.sanchez", Credentials.normalizeUsername("  ANA.SANCHEZ  "));
        assertDoesNotThrow(() -> Credentials.validateUsername("ana.sanchez"));
        assertDoesNotThrow(() -> Credentials.validatePassword("1234"));
        assertThrows(BusinessException.class, () -> Credentials.validateUsername(""));
        assertThrows(BusinessException.class, () -> Credentials.validateUsername("Ana Sanchez"));
        assertThrows(BusinessException.class, () -> Credentials.validatePassword("123"));
        assertThrows(BusinessException.class, () -> Credentials.validatePassword("    "));
    }

    @Test
    void autenticaEmpleadoYNormalizaElUsuario() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days) "
                + "VALUES(1,'Administrador','ADMIN',TRUE,22,11)");
        insertAppUser("admin", "demo1234", 1, null);
        conn.commit();

        AuthenticatedUser user = new Authenticate("  ADMIN  ", "demo1234").execute(conn);

        assertTrue(user.isEmployee());
        assertFalse(user.isMember());
        assertEquals("admin", user.username());
        assertEquals("Administrador", user.employee().getName());
        assertEquals(Role.ADMIN, user.employee().getRole());
    }

    @Test
    void autenticaSocio() throws Exception {
        sql("INSERT INTO club_member(id,name,birth_date,large_family,iban,nif,is_active) "
                + "VALUES(1,'Berta García','1995-01-15',FALSE,NULL,'11223344B',TRUE)");
        insertAppUser("berta", "demo1234", null, 1);
        conn.commit();

        AuthenticatedUser user = new Authenticate("berta", "demo1234").execute(conn);

        assertTrue(user.isMember());
        assertFalse(user.isEmployee());
        assertEquals("Berta García", user.member().getName());
    }

    @Test
    void autenticaAuditor() throws Exception {
        sql("INSERT INTO auditor(id,name) VALUES(1,'Auditor')");
        sql("INSERT INTO app_user(username,password_hash,auditor_id) VALUES(?,?,1)",
                "auditor", PasswordHasher.hash("demo1234"));
        conn.commit();

        AuthenticatedUser user = new Authenticate("auditor", "demo1234").execute(conn);

        assertTrue(user.isAuditor());
        assertFalse(user.isEmployee());
        assertFalse(user.isMember());
        assertEquals("Auditor", user.auditor().name());
    }

    @Test
    void rechazaCredencialesIncorrectasConMensajeGenerico() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(1,'Administrador','ADMIN',TRUE)");
        insertAppUser("admin", "demo1234", 1, null);
        conn.commit();

        BusinessException wrongPassword = assertThrows(BusinessException.class,
                () -> new Authenticate("admin", "incorrecta").execute(conn));
        BusinessException unknownUser = assertThrows(BusinessException.class,
                () -> new Authenticate("desconocido", "demo1234").execute(conn));

        assertEquals(Authenticate.INVALID_CREDENTIALS, wrongPassword.getMessage());
        assertEquals(Authenticate.INVALID_CREDENTIALS, unknownUser.getMessage());
    }

    @Test
    void distingueEmpleadoInactivoYSocioAnonimizado() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(1,'Inactivo','EMPLOYEE',FALSE)");
        insertAppUser("inactivo", "demo1234", 1, null);
        sql("INSERT INTO club_member(id,name,nif,is_active) VALUES(1,'Anonimizado','00000000A',FALSE)");
        insertAppUser("anonimizado", "demo1234", null, 1);
        conn.commit();

        BusinessException inactive = assertThrows(BusinessException.class,
                () -> new Authenticate("inactivo", "demo1234").execute(conn));
        BusinessException anonymized = assertThrows(BusinessException.class,
                () -> new Authenticate("anonimizado", "demo1234").execute(conn));

        assertEquals(Authenticate.INACTIVE_EMPLOYEE, inactive.getMessage());
        assertEquals(Authenticate.UNAVAILABLE_MEMBER, anonymized.getMessage());
    }

    @Test
    void addEmployeeCreaCredencialesEnLaMismaTransaccion() throws Exception {
        Employee employee = newEmployee("Nuevo empleado");
        Schedule schedule = newSchedule(employee);

        new AddEmployee(employee, schedule, "nuevo.empleado", "demo1234").execute(conn);
        conn.commit();

        assertEquals(1L, count("SELECT COUNT(*) FROM employee"));
        assertEquals(1L, count("SELECT COUNT(*) FROM app_user"));
        assertEquals("nuevo.empleado", value("SELECT username FROM app_user"));
        String hash = (String) value("SELECT password_hash FROM app_user");
        assertTrue(PasswordHasher.verify("demo1234", hash));
        assertEquals(1L, count("SELECT COUNT(*) FROM schedule"));
    }

    @Test
    void addEmployeeConUsuarioDuplicadoRevierteElAlta() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(99,'Existente','EMPLOYEE',TRUE)");
        insertAppUser("duplicado", "demo1234", 99, null);
        conn.commit();
        Employee employee = newEmployee("No debe guardarse");
        Schedule schedule = newSchedule(employee);

        assertThrows(BusinessException.class,
                () -> new AddEmployee(employee, schedule, "duplicado", "demo1234").execute(conn));
        conn.rollback();

        assertEquals(1L, count("SELECT COUNT(*) FROM employee"));
        assertEquals(1L, count("SELECT COUNT(*) FROM app_user"));
    }

    @Test
    void updateEmployeeCredentialsMantieneLaContrasenaSiEstaEnBlanco() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(1,'Empleado','EMPLOYEE',TRUE)");
        String originalHash = PasswordHasher.hash("original");
        sql("INSERT INTO app_user(username,password_hash,employee_id) VALUES(?,?,?)",
                "original", originalHash, 1);
        conn.commit();

        new UpdateEmployeeCredentials(1, "nuevo.usuario", "").execute(conn);
        conn.commit();

        assertEquals("nuevo.usuario", value("SELECT username FROM app_user WHERE employee_id=1"));
        assertEquals(originalHash, value("SELECT password_hash FROM app_user WHERE employee_id=1"));

        new UpdateEmployeeCredentials(1, "", "nueva1234").execute(conn);
        conn.commit();

        assertEquals("nuevo.usuario", value("SELECT username FROM app_user WHERE employee_id=1"));
        String updatedHash = (String) value("SELECT password_hash FROM app_user WHERE employee_id=1");
        assertNotEquals(originalHash, updatedHash);
        assertTrue(PasswordHasher.verify("nueva1234", updatedHash));
    }

    @Test
    void updateEmployeeCredentialsRechazaUnUsuarioOcupado() throws Exception {
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(1,'Uno','EMPLOYEE',TRUE)");
        sql("INSERT INTO employee(id,name,role,is_active) VALUES(2,'Dos','EMPLOYEE',TRUE)");
        insertAppUser("uno", "demo1234", 1, null);
        insertAppUser("dos", "demo1234", 2, null);
        conn.commit();

        assertThrows(BusinessException.class,
                () -> new UpdateEmployeeCredentials(1, "dos", "demo1234").execute(conn));
    }

    @Test
    void datosDemoTienenCredencialesParaTodosLosEmpleadosYSocios() throws Exception {
        runScript("populate.sql");
        conn.commit();

        assertEquals(13L, count("SELECT COUNT(*) FROM employee"));
        assertEquals(23L, count("SELECT COUNT(*) FROM club_member"));
        assertEquals(1L, count("SELECT COUNT(*) FROM auditor"));
        assertEquals(37L, count("SELECT COUNT(*) FROM app_user"));
        assertEquals(13L, count("SELECT COUNT(*) FROM app_user WHERE employee_id IS NOT NULL"));
        assertEquals(23L, count("SELECT COUNT(*) FROM app_user WHERE member_id IS NOT NULL"));
        assertEquals(1L, count("SELECT COUNT(*) FROM app_user WHERE auditor_id IS NOT NULL"));
        assertEquals(37L, count("SELECT COUNT(DISTINCT username) FROM app_user"));

        String hash = (String) value("SELECT password_hash FROM app_user WHERE username='admin'");
        assertTrue(PasswordHasher.verify("demo1234", hash));

        AuthenticatedUser admin = new Authenticate("admin", "demo1234").execute(conn);
        assertEquals("Administrador", admin.employee().getName());
        AuthenticatedUser member = new Authenticate("berta", "demo1234").execute(conn);
        assertEquals("Berta García", member.member().getName());
        AuthenticatedUser auditor = new Authenticate("auditor", "demo1234").execute(conn);
        assertEquals("Auditor", auditor.auditor().name());
    }

    private Employee newEmployee(String name) {
        Employee employee = new Employee();
        employee.setName(name);
        employee.setRole(Role.EMPLOYEE);
        employee.setActive(true);
        employee.setVacationDays(22);
        employee.setPersonalLeaveDays(11);
        return employee;
    }

    private Schedule newSchedule(Employee employee) {
        Schedule schedule = new Schedule();
        schedule.setEmployee(employee);
        schedule.setShiftType(ShiftType.FULL_TIME);
        schedule.setStartDate(LocalDate.now().plusWeeks(1).with(DayOfWeek.MONDAY));
        schedule.setEndDate(schedule.getStartDate().plusWeeks(4).minusDays(1));
        for (int day = 1; day <= 5; day++) {
            schedule.setStartTime(DayOfWeek.of(day), LocalTime.of(8, 0));
        }
        return schedule;
    }

    private void insertAppUser(String username, String password, Integer employeeId,
                               Integer memberId) throws Exception {
        sql("INSERT INTO app_user(username,password_hash,employee_id,member_id) VALUES(?,?,?,?)",
                username, PasswordHasher.hash(password), employeeId, memberId);
    }

    private void runScript(String name) throws Exception {
        try (var reader = Files.newBufferedReader(
                Path.of("src/main/resources/sqlScripts/" + name))) {
            RunScript.execute(conn, reader);
        }
    }

    private void sql(String query, Object... values) throws Exception {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private Object value(String query) throws Exception {
        try (Statement statement = conn.createStatement();
             var result = statement.executeQuery(query)) {
            assertTrue(result.next());
            return result.getObject(1);
        }
    }

    private long count(String query) throws Exception {
        return ((Number) value(query)).longValue();
    }
}
