package ips.clubmanagement.employee;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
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

public class TestEmployeeLeaveCoverage {

    @TempDir
    Path directory;

    @ParameterizedTest
    @ValueSource(strings = {"editVacationGap", "deleteVacationGap", "editPersonalLeaveGap",
            "deletePersonalLeaveGap", "editPending", "deletePending", "editRejected", "deleteRejected",
            "editCovered", "deleteCovered", "editLastDay", "deleteLastDay", "editOwnLeave"})
    void checkCoverage(String scenario) throws Exception {
        Path resources = directory.resolve("src/main/resources");
        Files.createDirectories(resources.resolve("config"));
        Files.createDirectories(resources.resolve("queries"));
        Files.createDirectories(resources.resolve("sqlScripts"));
        Files.writeString(resources.resolve("config/db.properties"), "datasource.driver=org.h2.Driver\n"
                + "datasource.url=jdbc:h2:mem:leave_coverage;MODE=MySQL;DB_CLOSE_DELAY=-1\n");
        Files.copy(Path.of("src/main/resources/sqlScripts/reset.sql"), resources.resolve("sqlScripts/reset.sql"));
        try (var files = Files.list(Path.of("src/main/resources/queries"))) {
            for (Path file : files.toList()) {
                Files.copy(file, resources.resolve("queries").resolve(file.getFileName()));
            }
        }
        String classpath = Arrays.stream(System.getProperty("surefire.test.class.path",
                        System.getProperty("java.class.path")).split(java.io.File.pathSeparator))
                .map(entry -> Path.of(entry).toAbsolutePath().toString())
                .collect(java.util.stream.Collectors.joining(java.io.File.pathSeparator));
        Path output = directory.resolve("output.txt");
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", classpath,
                TestEmployeeLeaveCoverage.class.getName(), scenario)
                .directory(directory.toFile()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "Tiempo de espera agotado: " + scenario);
            assertEquals(0, process.exitValue(), Files.readString(output));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args[0].equals("all")) {
            for (String scenario : new String[]{"editVacationGap", "deleteVacationGap", "editPersonalLeaveGap",
                    "deletePersonalLeaveGap", "editPending", "deletePending", "editRejected", "deleteRejected",
                    "editCovered", "deleteCovered", "editLastDay", "deleteLastDay", "editOwnLeave"}) {
                TestEmployeeLeaveCoverage test = new TestEmployeeLeaveCoverage();
                test.directory = Files.createTempDirectory(Path.of("target"), "employee-leave-");
                test.checkCoverage(scenario);
                System.out.println("OK: " + scenario);
            }
            return;
        }
        String scenario = args[0];
        AppDatabase database = new AppDatabase();
        database.createDatabase(false);
        LocalDate start = LocalDate.now().plusWeeks(1).with(DayOfWeek.MONDAY);
        LocalDate end = start.plusWeeks(6).minusDays(1);
        // Una ausencia posterior a la primera semana debe provocar una nueva comprobación.
        LocalDate leaveDay = start.plusWeeks(3);
        boolean blocked = scenario.endsWith("Gap") || scenario.endsWith("LastDay");
        try (Connection conn = database.getConnection(); var statement = conn.createStatement()) {
            statement.execute("INSERT INTO team(id,name) VALUES(1,'Equipo')");
            statement.execute("INSERT INTO employee(id,name,role,is_active,vacation_days,personal_leave_days,team_id) "
                    + "VALUES(1,'Original','EMPLOYEE',TRUE,22,11,1),(2,'Relevo','EMPLOYEE',TRUE,22,11,1),"
                    + "(3,'Tarde','EMPLOYEE',TRUE,22,11,1),(4,'Sábado','EMPLOYEE',TRUE,22,11,1),"
                    + "(5,'Tarde sábado','EMPLOYEE',TRUE,22,11,1)");
            statement.execute("INSERT INTO schedule(id,employee_id,start_date,end_date,shift_type,"
                    + "monday_start,tuesday_start,wednesday_start,thursday_start,friday_start,saturday_start) VALUES"
                    + "(1,1,'" + start + "','" + end + "','FULL_TIME','08:00','08:00','08:00','08:00','08:00',NULL),"
                    + "(2,2,'" + start + "','" + end + "','FULL_TIME','08:00','08:00','08:00','08:00','08:00',NULL),"
                    + "(3,3,'" + start + "','" + end + "','FULL_TIME','12:00','12:00','12:00','12:00','12:00',NULL),"
                    + "(4,4,'" + start + "','" + end + "','FULL_TIME',NULL,'08:00','08:00','08:00','08:00','08:00'),"
                    + "(5,5,'" + start + "','" + end + "','HALF_TIME',NULL,'16:00','16:00','16:00','16:00','16:00')");
            String status = scenario.endsWith("Pending") ? "PENDING"
                    : scenario.endsWith("Rejected") ? "REJECTED" : "APPROVED";
            String type = scenario.contains("PersonalLeave") ? "PERSONAL_LEAVE" : "VACATION";
            LocalDate leaveStart = scenario.endsWith("LastDay") ? start.minusWeeks(1) : leaveDay;
            LocalDate leaveEnd = scenario.endsWith("LastDay") ? start : leaveDay;
            int absentEmployee = scenario.endsWith("OwnLeave") ? 1 : 2;
            try (var insert = conn.prepareStatement("INSERT INTO leave_request "
                    + "(employee_id,start_date,end_date,type,status) VALUES(?,?,?,?,?)")) {
                insert.setInt(1, absentEmployee);
                insert.setObject(2, leaveStart);
                insert.setObject(3, leaveEnd);
                insert.setString(4, type);
                insert.setString(5, status);
                insert.executeUpdate();
            }
            if (scenario.endsWith("Covered")) {
                statement.execute("INSERT INTO employee(id,name,role,is_active,team_id) "
                        + "VALUES(6,'Otro relevo','EMPLOYEE',TRUE,1)");
                statement.execute("INSERT INTO schedule(employee_id,start_date,end_date,shift_type,"
                        + "monday_start,tuesday_start,wednesday_start,thursday_start,friday_start) "
                        + "VALUES(6,'" + start + "','" + end + "','FULL_TIME',"
                        + "'08:00','08:00','08:00','08:00','08:00')");
            }
            conn.commit();
            var employees = Factories.persistence.createEmployeeGateway();
            var schedules = Factories.persistence.createScheduleGateway();
            var employee = EmployeeCreator.createEmployee(employees.findById(1, conn).orElseThrow());
            var previous = schedules.findById(1, conn).orElseThrow();
            var schedule = ScheduleCreator.createSchedule(previous, employee);
            schedule.setStartTime(DayOfWeek.MONDAY, LocalTime.of(10, 0));
            employee.setName("Actualizado");
            Runnable operation = scenario.startsWith("delete")
                    ? () -> Factories.service.createEmployeeService().deleteEmployee(employee)
                    : () -> Factories.service.createEmployeeService().modificateEmployeeAndSchedule(employee, schedule);
            if (blocked) {
                BusinessException error = assertThrows(BusinessException.class, operation::run);
                assertTrue(error.getMessage().contains("El equipo se quedaría sin personal"));
                LocalDate expectedDate = scenario.endsWith("LastDay") ? start : leaveDay;
                assertTrue(error.getMessage().contains(expectedDate.format(
                        java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))));
            } else {
                operation.run();
            }
            try (var result = statement.executeQuery("SELECT name,is_active FROM employee WHERE id=1")) {
                assertTrue(result.next());
                assertEquals(blocked || scenario.startsWith("delete") ? "Original" : "Actualizado", result.getString(1));
                assertEquals(blocked || !scenario.startsWith("delete"), result.getBoolean(2));
            }
            if (scenario.startsWith("delete") && !blocked) {
                // El gateway solo devuelve jornadas de empleados activos; comprobamos la conservación en SQL.
                try (var result = statement.executeQuery("SELECT start_date,end_date,monday_start "
                        + "FROM schedule WHERE id=1 AND employee_id=1")) {
                    assertTrue(result.next());
                    assertEquals(previous.startDate(), result.getDate(1).toLocalDate());
                    assertEquals(previous.endDate(), result.getDate(2).toLocalDate());
                    assertEquals(previous.mondayStart(), result.getTime(3).toLocalTime());
                    assertFalse(result.next());
                }
            } else if (blocked) {
                assertEquals(previous, schedules.findById(1, conn).orElseThrow());
            } else {
                assertEquals(LocalTime.of(10, 0), schedules.findById(1, conn).orElseThrow().mondayStart());
            }
        }
    }
}
