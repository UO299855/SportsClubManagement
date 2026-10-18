package ips.clubmanagement.employee;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.ShiftType;
import ips.clubmanagement.model.entity.creation.EmployeeCreator;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

public class TestModificateEmployee {

    @TempDir
    Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"personalData", "schedule", "preserveStateAndTeam", "missingEmployee",
            "missingSchedule", "foreignSchedule", "overlap", "invalidPersonalData",
            "invalidSchedule", "rollback", "coverageGap", "openingGap", "saturdayGap",
            "inactiveCoverage", "otherTeamCoverage", "shortenedSchedule", "coverageDateGap",
            "coverageDateBoundary", "withoutTeam", "middayGap", "touchingShifts", "panels",
            "deleteCovered", "deleteGap", "deleteInactiveCoverage", "deleteOtherTeamCoverage",
            "deleteFutureGap", "deletePastOnly", "deleteCurrentGap", "deleteWithoutTeam", "deleteNoSchedule"})
    void updateEmployee(String scenario) throws Exception {
        prepareResources(directory);
        String classpath = Arrays.stream(System.getProperty("surefire.test.class.path",
                        System.getProperty("java.class.path")).split(java.io.File.pathSeparator))
                .map(entry -> Path.of(entry).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(java.io.File.pathSeparator));
        Path output = directory.resolve("output.txt");
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8",
                "-cp", classpath, TestModificateEmployee.class.getName(), scenario)
                .directory(directory.toFile()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Tiempo de espera agotado: " + scenario);
            assertEquals(0, process.exitValue(), Files.readString(output));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor();
        }
    }

    private static void prepareResources(Path directory) throws Exception {
        Path resources = directory.resolve("src/main/resources");
        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("queries"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.writeString(resources.resolve("config/db.properties"), "datasource.driver=org.h2.Driver\n"
                + "datasource.url=jdbc:h2:mem:update_employee;MODE=MySQL;DB_CLOSE_DELAY=-1\n");
        Files.copy(Path.of("src/main/resources/sqlScripts/reset.sql"), resources.resolve("sqlScripts/reset.sql"));
        try (var files = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path file : files.toList()) {
                Files.copy(file, resources.resolve("queries").resolve(file.getFileName()));
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("checkPanels")) {
            TestModificateEmployee test = new TestModificateEmployee();
            test.directory = Files.createTempDirectory(Path.of("target"), "employee-panels-");
            test.updateEmployee("panels");
            System.out.println("OK: conexión de paneles, guardado, desactivación, cancelación y errores");
            return;
        }
        // Standalone runner also allows these integration checks without Maven.
        if (args[0].equals("all") || args[0].equals("deleteChecks")) {
            for (String scenario : new String[]{"personalData", "schedule", "preserveStateAndTeam",
                    "missingEmployee", "missingSchedule", "foreignSchedule", "overlap",
                    "invalidPersonalData", "invalidSchedule", "rollback", "coverageGap", "openingGap",
                    "saturdayGap", "inactiveCoverage", "otherTeamCoverage", "shortenedSchedule",
                    "coverageDateGap", "coverageDateBoundary", "withoutTeam", "middayGap", "touchingShifts",
                    "deleteCovered", "deleteGap", "deleteInactiveCoverage", "deleteOtherTeamCoverage",
                    "deleteFutureGap", "deletePastOnly", "deleteCurrentGap", "deleteWithoutTeam", "deleteNoSchedule"}) {
                if (args[0].equals("deleteChecks") && !scenario.startsWith("delete")) continue;
                Path temporaryDirectory = Files.createTempDirectory(Path.of("target"), "update-employee-");
                TestModificateEmployee test = new TestModificateEmployee();
                test.directory = temporaryDirectory;
                test.updateEmployee(scenario);
                System.out.println("OK: " + scenario);
            }
            return;
        }
        AppDatabase database = new AppDatabase();
        database.createDatabase(false);
        try (Connection conn = database.getConnection(); var statement = conn.createStatement()) {
            // Los datos de prueba deben ser visibles para las conexiones del servicio.
            conn.setAutoCommit(true);
            statement.execute("INSERT INTO team(id,name) VALUES(1,'Equipo')");
            statement.execute("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days,team_id) "
                    + "VALUES(1,'Original','EMPLOYEE',TRUE,22,11,1),(2,'Otro','EMPLOYEE',TRUE,22,11,1),"
                    + "(3,'Tarde','EMPLOYEE',TRUE,22,11,1),(4,'Mañana sábado','EMPLOYEE',TRUE,22,11,1),"
                    + "(5,'Tarde sábado','EMPLOYEE',TRUE,22,11,1)");
            statement.execute("INSERT INTO schedule(id,employee_id,start_date,end_date,shift_type,monday_start,"
                    + "tuesday_start,wednesday_start,thursday_start,friday_start) "
                    + "VALUES(1,1,'2030-01-01','2030-01-31','FULL_TIME','09:00','09:00','09:00','09:00','09:00'),"
                    + "(2,2,'2030-01-01','2030-01-31','FULL_TIME','09:00','09:00','09:00','09:00','09:00'),"
                    + "(3,1,'2020-01-01','2020-01-31','FULL_TIME','09:00','09:00','09:00','09:00','09:00')");
            statement.execute("INSERT INTO schedule(id,employee_id,start_date,end_date,shift_type,monday_start,"
                    + "tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start) "
                    + "VALUES(4,3,'2030-01-01','2030-01-31','FULL_TIME','12:00','12:00','12:00','12:00','12:00',NULL),"
                    + "(5,4,'2030-01-01','2030-01-31','FULL_TIME',NULL,'09:00','09:00','09:00','09:00','09:00'),"
                    + "(6,5,'2030-01-01','2030-01-31','FULL_TIME',NULL,'12:00','12:00','12:00','12:00','12:00')");
            Employee employee = EmployeeCreator.createEmployee(Factories.persistence.createEmployeeGateway()
                    .findById(1, conn).orElseThrow());
            Schedule schedule = ScheduleCreator.createSchedule(Factories.persistence.createScheduleGateway()
                    .findById(1, conn).orElseThrow(), employee);
            employee.setName("  Actualizado  ");
            switch (args[0]) {
                case "personalData" -> {
                    employee.setVacationDays(15);
                    employee.setPersonalLeaveDays(8);
                    Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null);
                    var stored = Factories.persistence.createEmployeeGateway().findById(1, conn).orElseThrow();
                    assertEquals("Actualizado", stored.name());
                    assertEquals(15, stored.vacationDays());
                    assertEquals(8, stored.personalLeaveDays());
                    assertEquals(LocalTime.of(9, 0), Factories.persistence.createScheduleGateway()
                            .findById(1, conn).orElseThrow().mondayStart());
                }
                case "panels" -> {
                    statement.execute("UPDATE employee SET team_id=NULL WHERE id IN(1,2)");
                    statement.execute("UPDATE employee SET is_active=FALSE WHERE id=5");
                    TestEmployeePanels.check(database);
                }
                case "schedule" -> {
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
                    Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule);
                    assertEquals(LocalTime.of(10, 0), Factories.persistence.createScheduleGateway()
                            .findById(1, conn).orElseThrow().mondayStart());
                    assertEquals("Actualizado", Factories.persistence.createEmployeeGateway()
                            .findById(1, conn).orElseThrow().name());
                    assertEquals(2, Factories.persistence.createScheduleGateway().findByEmployeeId(1, conn).size());
                }
                case "preserveStateAndTeam" -> {
                    statement.execute("UPDATE employee SET is_active=FALSE WHERE id=1");
                    employee.setActive(true);
                    employee.setTeam(null);
                    Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null);
                    var stored = Factories.persistence.createEmployeeGateway().findById(1, conn).orElseThrow();
                    assertFalse(stored.isActive());
                    assertEquals(1, stored.teamId());
                }
                case "missingEmployee" -> {
                    employee.setId(999);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null));
                }
                case "missingSchedule" -> {
                    schedule.setId(999);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "foreignSchedule" -> {
                    schedule.setId(2);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "overlap" -> {
                    schedule.setStartDate(LocalDate.of(2020, 1, 31));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "invalidPersonalData" -> {
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(null, null));
                    employee.setId(null);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null));
                    employee.setId(1);
                    employee.setName(" ");
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null));
                    employee.setName("Actualizado");
                    employee.setRole(null);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null));
                    employee.setRole(Role.EMPLOYEE);
                    employee.setVacationDays(-1);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, null));
                }
                case "invalidSchedule" -> {
                    schedule.setEndDate(LocalDate.of(2030, 1, 6));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    schedule.setEndDate(LocalDate.of(2030, 1, 31));
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(9, 30));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(13, 0));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    schedule.setStartTime(DayOfWeek.MONDAY, null);
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    schedule.setStartTime(DayOfWeek.SUNDAY, LocalTime.of(9, 0));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "rollback" -> {
                    statement.execute("ALTER TABLE schedule ADD CONSTRAINT reject_shift CHECK (id<>1 OR monday_start=TIME '09:00:00')");
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertEquals(LocalTime.of(9, 0), Factories.persistence.createScheduleGateway()
                            .findById(1, conn).orElseThrow().mondayStart());
                }
                case "coverageGap" -> {
                    statement.execute("UPDATE schedule SET monday_start=NULL WHERE id=4");
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
                    BusinessException error = assertThrows(BusinessException.class,
                            () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertTrue(error.getMessage().contains("18:00"));
                    assertEquals(LocalTime.of(9, 0), Factories.persistence.createScheduleGateway()
                            .findById(1, conn).orElseThrow().mondayStart());
                }
                case "openingGap" -> {
                    statement.execute("UPDATE schedule SET monday_start=NULL WHERE id=2");
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
                    BusinessException error = assertThrows(BusinessException.class,
                            () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertTrue(error.getMessage().contains("09:00"));
                }
                case "saturdayGap" -> {
                    statement.execute("UPDATE schedule SET saturday_start=NULL WHERE id IN(5,6)");
                    BusinessException error = assertThrows(BusinessException.class,
                            () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertTrue(error.getMessage().contains("05/01/2030"));
                }
                case "inactiveCoverage" -> {
                    statement.execute("UPDATE employee SET is_active=FALSE WHERE id IN(3,5)");
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "otherTeamCoverage" -> {
                    statement.execute("INSERT INTO team(id,name) VALUES(2,'Otro equipo')");
                    statement.execute("UPDATE employee SET team_id=2 WHERE id IN(3,5)");
                    assertThrows(BusinessException.class, () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                }
                case "shortenedSchedule" -> {
                    statement.execute("UPDATE schedule SET monday_start=NULL WHERE id=4");
                    statement.execute("UPDATE schedule SET monday_start=TIME '12:00:00' WHERE id=1");
                    schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(12, 0));
                    schedule.setEndDate(LocalDate.of(2030, 1, 24));
                    BusinessException error = assertThrows(BusinessException.class,
                            () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertTrue(error.getMessage().contains("28/01/2030"));
                    assertEquals(LocalDate.of(2030, 1, 31), Factories.persistence.createScheduleGateway()
                            .findById(1, conn).orElseThrow().endDate());
                }
                case "coverageDateGap" -> {
                    statement.execute("UPDATE schedule SET end_date='2030-01-15' WHERE id IN(4,6)");
                    BusinessException error = assertThrows(BusinessException.class,
                            () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                    assertTrue(error.getMessage().contains("16/01/2030"));
                }
                case "coverageDateBoundary" -> {
                    statement.execute("UPDATE schedule SET end_date='2030-01-15' WHERE id IN(4,6)");
                    statement.execute("INSERT INTO schedule(employee_id,start_date,end_date,shift_type,monday_start,"
                            + "tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start) "
                            + "SELECT employee_id,DATE '2030-01-16',DATE '2030-01-31',shift_type,monday_start,"
                            + "tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start "
                            + "FROM schedule WHERE id IN(4,6)");
                    Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule);
                }
                case "withoutTeam" -> {
                    statement.execute("UPDATE employee SET team_id=NULL WHERE id=1");
                    Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule);
                    assertNull(Factories.persistence.createEmployeeGateway().findById(1, conn).orElseThrow().teamId());
                }
                case "middayGap", "touchingShifts" -> {
                    statement.execute("UPDATE schedule SET shift_type='HALF_TIME' WHERE id IN(2,4,5,6)");
                    statement.execute("UPDATE schedule SET monday_start=TIME '16:00',tuesday_start=TIME '16:00',"
                            + "wednesday_start=TIME '16:00',thursday_start=TIME '16:00',friday_start=TIME '16:00' WHERE id=4");
                    statement.execute("UPDATE schedule SET tuesday_start=TIME '16:00',wednesday_start=TIME '16:00',"
                            + "thursday_start=TIME '16:00',friday_start=TIME '16:00',saturday_start=TIME '16:00' WHERE id=6");
                    schedule.setShiftType(ShiftType.HALF_TIME);
                    if (args[0].equals("middayGap")) {
                        BusinessException error = assertThrows(BusinessException.class,
                                () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule));
                        assertTrue(error.getMessage().contains("13:00"));
                    } else {
                        for (DayOfWeek day : schedule.getStartTimes().keySet()) {
                            schedule.setStartTime(day, LocalTime.of(13, 0));
                        }
                        statement.execute("INSERT INTO employee(id,name,role,is_active,team_id) "
                                + "VALUES(6,'Relevo','EMPLOYEE',TRUE,1)");
                        statement.execute("INSERT INTO schedule(employee_id,start_date,end_date,shift_type,"
                                + "tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start) "
                                + "VALUES(6,'2030-01-01','2030-01-31','HALF_TIME','13:00','13:00','13:00','13:00','13:00')");
                        Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule);
                    }
                }
                case "deleteCovered", "deleteGap", "deleteInactiveCoverage", "deleteOtherTeamCoverage",
                        "deleteFutureGap", "deletePastOnly", "deleteCurrentGap", "deleteWithoutTeam", "deleteNoSchedule" -> {
                    LocalDate start = LocalDate.now().plusWeeks(1).with(DayOfWeek.MONDAY);
                    LocalDate end = start.plusWeeks(4).minusDays(1);
                    statement.execute("UPDATE schedule SET start_date='" + start + "',end_date='" + end
                            + "' WHERE id<>3");
                    // La cobertura de apertura debe seguir el horario actual del club.
                    try (var update = conn.prepareStatement("UPDATE schedule SET monday_start=?,tuesday_start=?,"
                            + "wednesday_start=?,thursday_start=?,friday_start=? WHERE id IN(1,2)")) {
                        for (int i = 1; i <= 5; i++) update.setObject(i, Schedule.OPENING_TIME);
                        update.executeUpdate();
                    }
                    try (var update = conn.prepareStatement("UPDATE schedule SET tuesday_start=?,wednesday_start=?,"
                            + "thursday_start=?,friday_start=?,saturday_start=? WHERE id=5")) {
                        for (int i = 1; i <= 5; i++) update.setObject(i, Schedule.OPENING_TIME);
                        update.executeUpdate();
                    }
                    boolean blocked = false;
                    switch (args[0]) {
                        case "deleteGap" -> {
                            statement.execute("UPDATE schedule SET monday_start=NULL WHERE id=2");
                            blocked = true;
                        }
                        case "deleteInactiveCoverage" -> {
                            statement.execute("UPDATE employee SET is_active=FALSE WHERE id=2");
                            blocked = true;
                        }
                        case "deleteOtherTeamCoverage" -> {
                            statement.execute("INSERT INTO team(id,name) VALUES(2,'Otro equipo')");
                            statement.execute("UPDATE employee SET team_id=2 WHERE id=2");
                            blocked = true;
                        }
                        case "deleteFutureGap" -> {
                            statement.execute("UPDATE schedule SET end_date='" + start.plusWeeks(1).minusDays(1)
                                    + "' WHERE id=2");
                            blocked = true;
                        }
                        case "deletePastOnly" -> {
                            statement.execute("UPDATE schedule SET start_date='2020-01-01',end_date='2020-01-31' WHERE id=1");
                        }
                        case "deleteCurrentGap" -> {
                            statement.execute("UPDATE schedule SET start_date='" + LocalDate.now().minusWeeks(1)
                                    + "' WHERE id=1");
                            blocked = true;
                        }
                        case "deleteWithoutTeam" -> statement.execute("UPDATE employee SET team_id=NULL WHERE id=1");
                        case "deleteNoSchedule" -> statement.execute("DELETE FROM schedule WHERE employee_id=1");
                    }
                    var schedulesBefore = Factories.persistence.createScheduleGateway().findByEmployeeId(1, conn);
                    // El equipo se obtiene de la base de datos, no del objeto recibido.
                    employee.setTeam(null);
                    if (blocked) {
                        BusinessException error = assertThrows(BusinessException.class,
                                () -> Factories.service.createEmployeeService().deleteEmployee(employee));
                        assertTrue(error.getMessage().contains("El equipo se quedaría sin personal"));
                        if (args[0].equals("deleteFutureGap")) {
                            assertTrue(error.getMessage().contains(start.plusWeeks(1).format(
                                    java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
                        }
                    } else {
                        Factories.service.createEmployeeService().deleteEmployee(employee);
                    }
                    assertEquals(blocked, Factories.persistence.createEmployeeGateway()
                            .findById(1, conn).orElseThrow().isActive());
                    assertEquals(schedulesBefore,
                            Factories.persistence.createScheduleGateway().findByEmployeeId(1, conn));
                }
                default -> throw new IllegalArgumentException(args[0]);
            }
            if (!args[0].equals("personalData") && !args[0].equals("schedule")
                    && !args[0].equals("preserveStateAndTeam") && !args[0].equals("coverageDateBoundary")
                    && !args[0].equals("withoutTeam") && !args[0].equals("touchingShifts")
                    && !args[0].equals("panels")) {
                assertEquals("Original", Factories.persistence.createEmployeeGateway()
                        .findById(1, conn).orElseThrow().name());
            }
        }
    }
}
