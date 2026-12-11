package clubmanagement.incident;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.tdg.incident.IncidentGateway.IncidentDto;
import clubmanagement.db.tdg.incident.IncidentCommentGateway.IncidentCommentDto;
import clubmanagement.db.tdg.incident.IncidentHistoryGateway.IncidentHistoryDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Facility;
import clubmanagement.model.entity.FacilityType;
import clubmanagement.model.entity.incident.IncidentType;
import clubmanagement.model.service.incident.IncidentService;

import org.apache.commons.dbutils.QueryRunner;
import org.apache.commons.dbutils.handlers.ArrayListHandler;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de integración de la HU 34904.
 * Cada escenario se ejecuta en el mismo proceso sobre una BD H2 en memoria recreada.
 * Las pruebas verifican las reglas de negocio.
 */
public class TestHU34904 {

    @ParameterizedTest(name = "HU34904 - {0}")
    @ValueSource(strings = {
            "createAndHistory",
            "validations",
            "allIncidentTypes",
            "ownIncidents",
            "facilities",
            "adminNeverAssigned",
            "createdIncidentDtoFields",
            "commentsDtoAndOrder"
    })
    void hu34904(String scenario) throws Exception {
        run(scenario);
    }

    /** Ejecuta el escenario en el mismo proceso, con la BD H2 en memoria recreada. */
    static void run(String scenario) throws Exception {

        AppDatabase db = new AppDatabase();

        db.createDatabase(false);
        seed(db);

        IncidentService service = Factories.service.forIncident();

        switch (scenario) {

            // CREACIÓN E HISTORIAL
            case "createAndHistory" -> {

                int id = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Fuga de agua"
                );

                assertTrue(id > 0);

                Object[] incident = single(
                        db,
                        "SELECT creator_id,facility_id,assignee_id,"
                                + "type,status,description,created_at "
                                + "FROM incident WHERE id=?",
                        id
                );

                assertEquals(2, number(incident[0]));
                assertEquals(1, number(incident[1]));
                assertEquals(2, number(incident[2]));
                assertEquals("FACILITIES", incident[3]);
                assertEquals("ASSIGNED", incident[4]);
                assertEquals("Fuga de agua", incident[5]);
                assertNotNull(incident[6]);

                assertEquals(2, count(db, "incident_history"));

                List<Object[]> history = query(
                        db,
                        "SELECT change_type,previous_value,new_value "
                                + "FROM incident_history "
                                + "WHERE incident_id=? ORDER BY id",
                        id
                );

                assertEquals("ASSIGNMENT", history.get(0)[0]);
                assertEquals("2", history.get(0)[2]);

                assertEquals("STATUS", history.get(1)[0]);
                assertEquals("OPEN", history.get(1)[1]);
                assertEquals("ASSIGNED", history.get(1)[2]);
            }

            // EMPLEADO CON MENOS INCIDENCIAS

            // EMPLEADOS DE OTRO EQUIPO

            // EMPLEADOS SIN JORNADA

            // UNICO EMPLEADO CON TURNO VALIDO

            // SIN EMPLEADOS DISPONIBLES

            // INCIDENCIA DUPLICADA EL MISMO DÍA

            // DUPLICADO DE OTRO EMPLEADO

            // DIFERENTES TIPOS E INSTALACIONES

            // INCIDENCIAS CERRADAS Y DE DÍAS ANTERIORES

            // VALIDACIONES
            case "validations" -> {

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                0, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                99, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                4, 1, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 0, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 99, IncidentType.OTHER, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, null, "Texto"
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, IncidentType.OTHER, null
                        )
                );

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.createIncident(
                                2, 1, IncidentType.OTHER, " \n "
                        )
                );

                assertEquals(0, count(db, "incident"));
                assertEquals(0, count(db, "incident_comment"));
                assertEquals(0, count(db, "incident_history"));
            }

            // CUATRO TIPOS DE INCIDENCIA
            case "allIncidentTypes" -> {

                IncidentType[] types = IncidentType.values();

                assertEquals(4, types.length);

                for (IncidentType type : types) {

                    int id = service.createIncident(
                            2,
                            1,
                            type,
                            "Incidencia " + type
                    );

                    assertEquals(
                            type.name(),
                            single(
                                    db,
                                    "SELECT type FROM incident WHERE id=?",
                                    id
                            )[0]
                    );
                }

                assertEquals(4, count(db, "incident"));
            }

            // CONSULTAR INCIDENCIAS PROPIAS
            case "ownIncidents" -> {

                int ana = service.createIncident(
                        2,
                        1,
                        IncidentType.FACILITIES,
                        "Ana"
                );

                int bruno = service.createIncident(
                        3,
                        2,
                        IncidentType.PLATFORM,
                        "Bruno"
                );

                List<IncidentDto> mine =
                        service.findIncidentsCreatedBy(2);

                assertEquals(1, mine.size());
                assertEquals(ana, mine.get(0).id());

                List<IncidentDto> his =
                        service.findIncidentsCreatedBy(3);

                assertEquals(1, his.size());
                assertEquals(bruno, his.get(0).id());

                assertThrows(
                        IllegalArgumentException.class,
                        () -> service.findIncidentsCreatedBy(4)
                );
            }

            // COMENTARIOS Y CAMBIO DE ESTADO

            // COMENTARIO SIN CAMBIO DE ESTADO

            // PERMISOS Y VALIDACIONES DE COMENTARIOS

            // CONSULTAR INSTALACIONES
            case "facilities" -> {

                List<Facility> facilities =
                        service.findAllFacilities();

                assertEquals(2, facilities.size());

                assertEquals(
                        List.of("Gym", "Pool"),
                        facilities.stream()
                                .map(Facility::getName)
                                .toList()
                );

                assertEquals(2, facilities.get(0).getId());

                assertEquals(
                        FacilityType.GYM,
                        facilities.get(0).getType()
                );
            }

            // VARIOS AVISOS EQUIVALENTES SOLO CREAN UNA INCIDENCIA

            // UNA INCIDENCIA PENDIENTE DE RESPUESTA SIGUE CONSIDERANDOSE ABIERTA

            // EL DUPLICADO SE CALCULA POR DIA NATURAL Y NO POR HORA

            // DESPUES DE CERRAR SE ADMITE OTRA INCIDENCIA DEL MISMO TIPO

            // MISMA INSTALACION Y TIPO EN DISTINTO DIA NATURAL

            // PENDING_REPLY CUENTA COMO INCIDENCIA PENDIENTE PARA EL REPARTO

            // LAS INCIDENCIAS CERRADAS NO DEBEN PENALIZAR EL REPARTO

            // UN TRABAJADOR INACTIVO NO ES CANDIDATO

            // EL CANDIDATO DEBE PERTENECER AL EQUIPO DE LA INSTALACION

            // EL ADMINISTRADOR NO PUEDE SER ASIGNADO, AUNQUE TENGA TURNO
            case "adminNeverAssigned" -> {
                insertSchedule(db, 1, "'08:00:00'");
                update(db, "UPDATE employee SET is_active=FALSE WHERE id IN (2,3)");
                assertThrows(IllegalStateException.class,
                        () -> service.createIncident(1, 1, IncidentType.OTHER, "Sin empleados"));
                assertEquals(0, count(db, "incident"));
            }

            // EL EMPLEADO SIN EQUIPO NO CONSERVA LA ASIGNACION A LA INSTALACION

            // NO SE PUEDE ASIGNAR AL EMPLEADO SI SU JORNADA YA EXPIRO

            // UNA JORNADA SIN HORAS DE TRABAJO NO ES ELEGIBLE

            // DTO DE CONSULTA: ID, INSTALACION, ESTADO, DESCRIPCION Y ASIGNADO
            case "createdIncidentDtoFields" -> {
                int id = service.createIncident(2, 1, IncidentType.PLATFORM, "Problema plataforma");
                List<IncidentDto> rows = service.findIncidentsCreatedBy(2);
                assertEquals(1, rows.size());
                IncidentDto dto = rows.get(0);
                assertEquals(id, dto.id());
                assertEquals("Pool", dto.facilityName());
                assertEquals("PLATFORM", dto.type());
                assertEquals("ASSIGNED", dto.status());
                assertEquals("Problema plataforma", dto.description());
                assertEquals("Ana", dto.employeeName());
                assertNotNull(dto.createdAt());
            }

            // COMENTARIOS: CAMPOS DEL DTO, AUTORIA Y ORDEN DE INSERCION
            case "commentsDtoAndOrder" -> {
                int id = service.createIncident(2, 1, IncidentType.OTHER, "Original");
                service.addComment(id, 2, "Primera nota");
                service.addComment(id, 2, "Segunda nota");
                List<IncidentCommentDto> rows = service.findIncidentComments(id, 2);
                assertEquals(2, rows.size());
                assertEquals("Primera nota", rows.get(0).content());
                assertEquals("Segunda nota", rows.get(1).content());
                for (IncidentCommentDto row : rows) {
                    assertEquals(2, row.authorId());
                    assertEquals("Ana", row.authorName());
                    assertNotNull(row.createdAt());
                    assertNotNull(row.id());
                }
                assertEquals("Original", single(db,
                        "SELECT description FROM incident WHERE id=?", id)[0]);
            }

            // HISTORICO: CAMPOS DTO, ORDEN Y AUTORIA AUTOMATICA

            // SI FALLA EL HISTORICO, NO QUEDA INCIDENCIA NI ASIGNACION A MEDIAS

            // SI FALLA UN AVISO DUPLICADO, NO SE DUPLICA NI CAMBIA LA INCIDENCIA

            default -> throw new IllegalArgumentException(
                    "Escenario desconocido: " + scenario
            );
        }
    }

    // DATOS INICIALES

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
                        + "(4,'Inactivo','EMPLOYEE',FALSE,1),"
                        + "(5,'Otro equipo','EMPLOYEE',TRUE,2)"
        );

        update(
                db,
                "INSERT INTO facility("
                        + "id,name,type,team_id) VALUES "
                        + "(1,'Pool','POOL',1),"
                        + "(2,'Gym','GYM',1)"
        );

        insertSchedule(db, 2, "'08:00:00'");
        insertSchedule(db, 3, "'08:00:00'");
        insertSchedule(db, 5, "'08:00:00'");
    }

    // CREAR JORNADAS

    private static void insertSchedule(
            AppDatabase db,
            int employeeId,
            String startTime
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
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ","
                        + startTime + ")",
                employeeId
        );
    }

    // MÉTODOS AUXILIARES

    private static void update(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection c = db.getConnection()) {

            new QueryRunner().update(
                    c,
                    sql,
                    values
            );
            c.commit();
        }
    }

    private static List<Object[]> query(
            AppDatabase db,
            String sql,
            Object... values
    ) throws SQLException {

        try (Connection c = db.getConnection()) {

            return new QueryRunner().query(
                    c,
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

        List<Object[]> rows = query(
                db,
                sql,
                values
        );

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

        return number(
                single(
                        db,
                        "SELECT COUNT(*) FROM " + table
                )[0]
        );
    }

    private static int number(Object value) {
        return ((Number) value).intValue();
    }

    private static int assignee(
            AppDatabase db,
            int incidentId
    ) throws SQLException {

        return number(
                single(
                        db,
                        "SELECT assignee_id FROM incident WHERE id=?",
                        incidentId
                )[0]
        );
    }

    private static String status(
            AppDatabase db,
            int incidentId
    ) throws SQLException {

        return (String) single(
                db,
                "SELECT status FROM incident WHERE id=?",
                incidentId
        )[0];
    }
}
