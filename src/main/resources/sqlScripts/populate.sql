-- =========================================================
-- POPULATE.SQL
-- Datos iniciales válidos para Club Management
--
-- Reglas cubiertas:
-- - Centro abierto de lunes a sábado, 08:00-20:00
-- - Equipos de al menos 2 empleados
-- - Cada empleado pertenece como máximo a un equipo
-- - Varias instalaciones por equipo
-- - Jornada completa: 8 h/día y 40 h/semana
-- - Sin jornadas partidas
-- - Cobertura continua 08:00-20:00
-- - Jornadas vigentes durante los próximos 90 días
-- - Mediciones únicamente sobre piscinas
-- - Mediciones dentro de los umbrales permitidos
-- - Incidencias coherentes con tipos/estados del modelo
-- =========================================================


-- =========================================================
-- 1. EQUIPOS
-- =========================================================

INSERT INTO team (name)
VALUES ('Equipo Mantenimiento A');

INSERT INTO team (name)
VALUES ('Equipo Mantenimiento B');


-- =========================================================
-- 2. EMPLEADOS
--
-- Empleado 1: administrador, no pertenece a equipo de
-- mantenimiento.
--
-- Cada equipo tiene 4 empleados:
--   - 2 para cubrir 08:00-16:00
--   - 2 para cubrir 12:00-20:00
--
-- Unos trabajan L-V y otros M-S.
-- =========================================================

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Administrador', 'ADMIN', TRUE, 22, 11, NULL);


-- Equipo A

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Ana', 'EMPLOYEE', TRUE, 22, 11, 1);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Bruno', 'EMPLOYEE', TRUE, 22, 11, 1);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Carlos', 'EMPLOYEE', TRUE, 22, 11, 1);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Diana', 'EMPLOYEE', TRUE, 22, 11, 1);


-- Equipo B

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Elena', 'EMPLOYEE', TRUE, 22, 11, 2);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Fernando', 'EMPLOYEE', TRUE, 22, 11, 2);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Gabriela', 'EMPLOYEE', TRUE, 22, 11, 2);

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Hugo', 'EMPLOYEE', TRUE, 22, 11, 2);


-- =========================================================
-- 3. INSTALACIONES
--
-- Cada equipo mantiene varias instalaciones.
-- =========================================================

-- Equipo A

INSERT INTO facility (name, type, team_id, capacity)
VALUES ('Piscina Interior', 'POOL', 1, 30);

INSERT INTO facility (name, type, alias, team_id,capacity)
VALUES ('Piscina Exterior', 'POOL', 'piscinaExterior', 1,50);

INSERT INTO facility (name, type, team_id, capacity)
VALUES ('Vestuario Principal', 'LOCKER_ROOM', 1, 20);


-- Equipo B

INSERT INTO facility (name, type, team_id, capacity)
VALUES ('Gimnasio Principal', 'GYM', 2, 40);

INSERT INTO facility (name, type, alias, team_id, capacity)
VALUES ('Pista de Tenis 1', 'TENNIS_COURT', 'tenis1',2,4);

INSERT INTO facility (name, type, team_id, capacity)
VALUES ('Pista de Tenis 2', 'TENNIS_COURT', 2, 4);

-- HU 35925 - Group booking facilities
INSERT INTO facility (name, type, alias, team_id, capacity)
VALUES ('Pista de Padel 1', 'PADEL', 'padel1', 2, 4);

INSERT INTO facility (name, type, alias, team_id, capacity)
VALUES ('Campo de Futbol 7', 'FOOTBALL', 'futbol7', 2, 32);


-- =========================================================
-- 4. JORNADAS
--
-- Apertura: 08:00 - 20:00.
--
-- Cada equipo:
--
-- Empleado A:
-- L-V 08:00-16:00
--
-- Empleado B:
-- M-S 08:00-16:00
--
-- Empleado C:
-- L-V 12:00-20:00
--
-- Empleado D:
-- M-S 12:00-20:00
--
-- Todos trabajan:
-- 5 días * 8 horas = 40 horas semanales.
--
-- Se garantiza cobertura:
-- Lunes:       08:00-20:00
-- Martes-V:    08:00-20:00
-- Sábado:      08:00-20:00
--
-- Durante los próximos 90 días.
-- =========================================================


-- ==========================
-- EQUIPO A
-- ==========================

-- Ana: lunes-viernes, 08:00-16:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           2,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           NULL,
           NULL
       );


-- Bruno: martes-sábado, 08:00-16:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           3,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           NULL,
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           NULL
       );


-- Carlos: lunes-viernes, 12:00-20:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           4,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           NULL,
           NULL
       );


-- Diana: martes-sábado, 12:00-20:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           5,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           NULL,
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           NULL
       );


-- ==========================
-- EQUIPO B
-- ==========================

-- Elena: lunes-viernes, 08:00-16:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           6,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           NULL,
           NULL
       );


-- Fernando: martes-sábado, 08:00-16:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           7,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           NULL,
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           '08:00',
           NULL
       );


-- Gabriela: lunes-viernes, 12:00-20:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           8,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           NULL,
           NULL
       );


-- Hugo: martes-sábado, 12:00-20:00
INSERT INTO schedule (
    employee_id,
    start_date,
    end_date,
    shift_type,
    monday_start,
    tuesday_start,
    wednesday_start,
    thursday_start,
    friday_start,
    saturday_start,
    sunday_start
)
VALUES (
           9,
           CURRENT_DATE,
           DATEADD('DAY', 90, CURRENT_DATE),
           'FULL_TIME',
           NULL,
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           '12:00',
           NULL
       );


-- =========================================================
-- 5. SOLICITUDES DE AUSENCIA
--
-- No introducimos inicialmente ausencias APPROVED que
-- puedan romper la cobertura de instalaciones.
--
-- Esta solicitud está pendiente, por lo que aún no afecta
-- a la disponibilidad efectiva.
-- =========================================================

INSERT INTO leave_request (
    employee_id,
    start_date,
    end_date,
    type,
    status
)
VALUES (
           2,
           DATEADD('DAY', 30, CURRENT_DATE),
           DATEADD('DAY', 34, CURRENT_DATE),
           'VACATION',
           'REJECTED'
       );


-- Una solicitud de asunto propio rechazada.
INSERT INTO leave_request (
    employee_id,
    start_date,
    end_date,
    type,
    status
)
VALUES (
           6,
           DATEADD('DAY', 15, CURRENT_DATE),
           DATEADD('DAY', 15, CURRENT_DATE),
           'PERSONAL_LEAVE',
           'REJECTED'
       );


-- =========================================================
-- 6. INCIDENCIAS
--
-- IncidentType:
-- FACILITIES
-- PLATFORM
-- ECONOMIC
-- OTHER
--
-- IncidentStatus:
-- OPEN
-- ASSIGNED
-- PENDING_REPLY
-- CLOSED
--
-- No hay dos incidencias no cerradas del mismo tipo,
-- instalación y día.
-- =========================================================


-- Incidencia 1
-- Piscina Interior
-- Asignada a Bruno
INSERT INTO incident (
    facility_id,
    creator_id,
    assignee_id,
    type,
    status,
    description,
    created_at
)
VALUES (
           1,
           2,
           3,
           'FACILITIES',
           'ASSIGNED',
           'Se detecta una fuga de agua junto al borde de la piscina interior.',
           DATEADD('DAY', -3, CURRENT_TIMESTAMP)
       );


-- Incidencia 2
-- Gimnasio
-- Asignada a Fernando
INSERT INTO incident (
    facility_id,
    creator_id,
    assignee_id,
    type,
    status,
    description,
    created_at
)
VALUES (
           4,
           6,
           7,
           'FACILITIES',
           'ASSIGNED',
           'Una máquina del gimnasio presenta un funcionamiento anómalo.',
           DATEADD('DAY', -2, CURRENT_TIMESTAMP)
       );


-- Incidencia 3
-- Plataforma
-- Asignada a Diana
INSERT INTO incident (
    facility_id,
    creator_id,
    assignee_id,
    type,
    status,
    description,
    created_at
)
VALUES (
           2,
           4,
           5,
           'PLATFORM',
           'PENDING_REPLY',
           'No se muestran correctamente los datos de la instalación.',
           DATEADD('DAY', -1, CURRENT_TIMESTAMP)
       );


-- Incidencia cerrada.
INSERT INTO incident (
    facility_id,
    creator_id,
    assignee_id,
    type,
    status,
    description,
    created_at
)
VALUES (
           5,
           8,
           9,
           'FACILITIES',
           'CLOSED',
           'La iluminación de la pista de tenis no funcionaba correctamente.',
           DATEADD('DAY', -10, CURRENT_TIMESTAMP)
       );


-- =========================================================
-- 7. HISTÓRICO DE INCIDENCIAS
--
-- El histórico refleja cambios reales de las incidencias.
-- author_id NULL representa una operación automática
-- realizada por el sistema.
-- =========================================================


-- Asignación automática incidencia 1
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           1,
           NULL,
           'ASSIGNMENT',
           NULL,
           '3',
           DATEADD('DAY', -3, CURRENT_TIMESTAMP)
       );


-- OPEN -> ASSIGNED incidencia 1
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           1,
           NULL,
           'STATUS',
           'OPEN',
           'ASSIGNED',
           DATEADD('DAY', -3, CURRENT_TIMESTAMP)
       );


-- Asignación automática incidencia 2
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           2,
           NULL,
           'ASSIGNMENT',
           NULL,
           '7',
           DATEADD('DAY', -2, CURRENT_TIMESTAMP)
       );


-- OPEN -> ASSIGNED incidencia 2
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           2,
           NULL,
           'STATUS',
           'OPEN',
           'ASSIGNED',
           DATEADD('DAY', -2, CURRENT_TIMESTAMP)
       );


-- Incidencia 3 asignada automáticamente
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           3,
           NULL,
           'ASSIGNMENT',
           NULL,
           '5',
           DATEADD('DAY', -1, CURRENT_TIMESTAMP)
       );


-- OPEN -> ASSIGNED
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           3,
           NULL,
           'STATUS',
           'OPEN',
           'ASSIGNED',
           DATEADD('DAY', -1, CURRENT_TIMESTAMP)
       );


-- El empleado asignado solicita más detalles
INSERT INTO incident_history (
    incident_id,
    author_id,
    change_type,
    previous_value,
    new_value,
    created_at
)
VALUES (
           3,
           5,
           'STATUS',
           'ASSIGNED',
           'PENDING_REPLY',
           DATEADD('HOUR', 1, DATEADD('DAY', -1, CURRENT_TIMESTAMP))
       );


-- =========================================================
-- 8. COMENTARIOS
-- =========================================================


-- El asignado de la incidencia 3 solicita más información.
INSERT INTO incident_comment (
    incident_id,
    author_id,
    content,
    created_at
)
VALUES (
           3,
           5,
           'Necesito más detalles sobre el error que aparece en pantalla.',
           DATEADD('HOUR', 1, DATEADD('DAY', -1, CURRENT_TIMESTAMP))
       );


-- Comentario del creador de la incidencia 1.
INSERT INTO incident_comment (
    incident_id,
    author_id,
    content,
    created_at
)
VALUES (
           1,
           2,
           'La fuga se encuentra junto al acceso lateral de la piscina.',
           DATEADD('HOUR', 1, DATEADD('DAY', -3, CURRENT_TIMESTAMP))
       );


-- =========================================================
-- 9. MEDICIONES DE AGUA
--
-- Solo se realizan sobre instalaciones POOL.
--
-- Valores válidos:
--
-- pH:              6.0 - 9.0
-- Cloro:           > 0 y < 5 ppm
-- Alcalinidad:     40 - 200 ppm
-- Ácido cianúrico: < 75 ppm
-- Dureza cálcica:  50 - 899 ppm
-- =========================================================


-- Piscina Interior
INSERT INTO water_measurement (
    facility_id,
    employee_id,
    measured_at,
    ph,
    free_chlorine,
    alkalinity,
    cyanuric_acid,
    calcium_hardness
)
VALUES (
           1,
           2,
           CURRENT_TIMESTAMP,
           7.20,
           1.50,
           100.00,
           35.00,
           250.00
       );


-- Piscina Exterior
INSERT INTO water_measurement (
    facility_id,
    employee_id,
    measured_at,
    ph,
    free_chlorine,
    alkalinity,
    cyanuric_acid,
    calcium_hardness
)
VALUES (
           2,
           3,
           CURRENT_TIMESTAMP,
           7.60,
           2.00,
           120.00,
           40.00,
           300.00
       );

-- =========================================================
-- 10. SOCIOS, CURSILLOS, INSCRIPCIONES Y RECIBOS
-- =========================================================

INSERT INTO club_member (name, birth_date, large_family, iban, nif) VALUES
                                                                        ('Carlos García', '1990-05-12', TRUE, 'ES9121000418450200051332', '12345678Z'),
                                                                        ('Laura Martínez', '1985-11-23', FALSE, 'ES7620770024003102575766', '87654321X'),
                                                                        ('Miguel López', '2000-02-15', TRUE, 'ES6000491500051234567892', '23456789D'),
                                                                        ('Ana Sánchez', '1995-07-30', FALSE, 'ES9420805801101234567891', '34567890V'),
                                                                        ('David Fernández', '1988-09-10', TRUE, 'ES6621000418401234567891', '45678901H'),
                                                                        ('Lucía Pérez', '2002-03-18', FALSE, 'ES7100302053091234567895', '56789012J'),
                                                                        ('Javier Gómez', '1975-12-05', TRUE, 'ES1000492352082414205416', '67890123L'),
                                                                        ('Marta Ruiz', '1998-06-22', FALSE, 'ES7921000813610123456789', '78901234P'),
                                                                        ('Pablo Díaz', '1992-01-14', TRUE, 'ES1521000418450200051333', '89012345R'),
                                                                        ('Elena Moreno', '2001-08-09', FALSE, 'ES4421000418450200051334', '90123456M');


INSERT INTO course (
    name,
    sport,
    description,
    start_date,
    end_date,
    monday,
    tuesday,
    wednesday,
    thursday,
    friday,
    saturday,
    start_time,
    end_time,
    max_places,
    trainer_id,
    facility_id
)
VALUES
    (
        'Natación Infantil',
        'Natación',
        'Cursillo mensual de natación para socios infantiles.',
        DATEADD('MONTH', -2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        DATEADD('MONTH', 2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        TRUE, FALSE, TRUE, FALSE, FALSE, FALSE,
        '17:00', '18:00', 12, 2, 1
    ),
    (
        'Aquagym para adultos',
        'Aquagym',
        'Cursillo mensual de actividad física en el agua.',
        DATEADD('MONTH', -2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        DATEADD('MONTH', 2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        FALSE, TRUE, FALSE, TRUE, FALSE, FALSE,
        '18:00', '19:00', 15, 3, 2
    ),
    (
        'Tenis iniciación - Grupo 1',
        'Tenis',
        'Cursillo mensual de iniciación al tenis.',
        DATEADD('MONTH', -2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        DATEADD('MONTH', 2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        FALSE, FALSE, FALSE, FALSE, FALSE, TRUE,
        '10:00', '11:30', 8, 4, 5
    ),
    (
        'Gimnasio Funcional',
        'Entrenamiento funcional',
        'Cursillo mensual de entrenamiento funcional.',
        DATEADD('MONTH', -2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        DATEADD('MONTH', 2, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
        TRUE, FALSE, TRUE, FALSE, TRUE, FALSE,
        '19:00', '20:00', 20, 5, 4
    );


-- Inscripciones del mes actual.
INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
VALUES
    (1, 1, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (2, 2, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (3, 3, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (4, 4, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (5, 1, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (1, 2, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (2, 3, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (3, 4, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    -- Inscripciones sin recibo: el administrador debe generar el recibo manualmente
    -- desde la ventana "Generar recibos".
    (6, 1, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (6, 2, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (7, 3, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (8, 4, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (8, 1, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (9, 2, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (10, 4, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
    (10, 3, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE));


-- Inscripciones del mes anterior.
INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
VALUES
    (1, 1,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (2, 2,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (3, 3,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (4, 4,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (5, 1,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (5, 2,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    -- Inscripciones del mes anterior sin recibo, pendientes de generación manual.
    (6, 1,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
    (7, 2,
     DATEADD('DAY', 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)));


-- Recibos del mes actual. Cada recibo agrupa todos los cursillos del socio ese mes.
INSERT INTO receipt (id, member_id, emission_date, value_date, amount, status)
VALUES
    (1, 1, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE), 50.00, 'GENERATED'),
    (2, 2, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE), 50.00, 'ISSUED'),
    (3, 3, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE), 50.00, 'ACCEPTED'),
    (4, 4, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE), 25.00, 'RETURNED'),
    (5, 5, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE), 25.00, 'GENERATED');

INSERT INTO receipt_course (receipt_id, course_id, amount)
VALUES
    (1, 1, 25.00),
    (1, 2, 25.00),
    (2, 2, 25.00),
    (2, 3, 25.00),
    (3, 3, 25.00),
    (3, 4, 25.00),
    (4, 4, 25.00),
    (5, 1, 25.00);


-- Recibos del mes anterior.
INSERT INTO receipt (id, member_id, emission_date, value_date, amount, status)
VALUES
    (6, 1,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     25.00, 'GENERATED'),
    (7, 2,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     25.00, 'ISSUED'),
    (8, 3,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     25.00, 'ACCEPTED'),
    (9, 4,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     25.00, 'RETURNED'),
    (10, 5,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     50.00, 'GENERATED'),
    -- Recibo del socio 6 generado antes de su inscripción tardía
    (11, 6,
     DATEADD('DAY', 5, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))),
     DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
     25.00, 'GENERATED');

INSERT INTO receipt_course (receipt_id, course_id, amount)
VALUES
    (6, 1, 25.00),
    (7, 2, 25.00),
    (8, 3, 25.00),
    (9, 4, 25.00),
    (10, 1, 25.00),
    (10, 2, 25.00),
    (11, 2, 25.00);

-- =========================================================
-- 10. ENTRENADORES Y CURSILLOS
--
-- Entrenadores sin equipo, con jornadas vigentes 90 días.
-- Los cursillos coincidentes reservan su máximo de plazas.
-- =========================================================

INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Laura', 'TRAINER', TRUE, 22, 11, NULL),
    ('Marcos', 'TRAINER', TRUE, 22, 11, NULL),
    ('Sara', 'TRAINER', TRUE, 22, 11, NULL);

-- Laura (10): lunes-viernes, 08:00-16:00.
-- Marcos (11): lunes-viernes, 12:00-20:00.
-- Sara (12): martes-sábado, 08:00-16:00.
INSERT INTO schedule (
    employee_id, start_date, end_date, shift_type,
    monday_start, tuesday_start, wednesday_start, thursday_start,
    friday_start, saturday_start, sunday_start
)
VALUES
    (10, CURRENT_DATE, DATEADD('DAY', 90, CURRENT_DATE), 'FULL_TIME',
     '08:00', '08:00', '08:00', '08:00', '08:00', NULL, NULL),
    (11, CURRENT_DATE, DATEADD('DAY', 90, CURRENT_DATE), 'FULL_TIME',
     '12:00', '12:00', '12:00', '12:00', '12:00', NULL, NULL),
    (12, CURRENT_DATE, DATEADD('DAY', 90, CURRENT_DATE), 'FULL_TIME',
     NULL, '08:00', '08:00', '08:00', '08:00', '08:00', NULL);

-- Natación y aquagym coinciden martes y jueves de 10:30 a 11:00:
-- 12 + 10 = 22 plazas de las 30 de la piscina interior.
INSERT INTO course (
    name, sport, description, start_date, end_date,
    monday, tuesday, wednesday, thursday, friday, saturday,
    start_time, end_time, max_places, trainer_id, facility_id
)
VALUES
    ('Natación iniciación - Grupo 1', 'Natación', 'Aprendizaje de las técnicas básicas de natación.',
     CURRENT_DATE, DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, TRUE, FALSE, TRUE, FALSE, FALSE, '10:00', '11:00', 12, 10, 1),
    ('Iniciación a aquagym - Grupo 1', 'Aquagym', 'Ejercicio suave en el agua.',
     CURRENT_DATE, DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, TRUE, FALSE, TRUE, FALSE, FALSE, '10:30', '11:30', 10, 12, 1),
    ('Pilates para mejorar la postura - Grupo 1', 'Pilates', 'Movilidad, postura y fortalecimiento muscular.',
     DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 60, CURRENT_DATE),
     TRUE, FALSE, FALSE, TRUE, FALSE, FALSE, '17:00', '18:00', 15, 11, 4),
    ('Fuerza y resistencia funcional', 'Entrenamiento funcional', 'Ejercicios de fuerza y resistencia.',
     DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, TRUE, FALSE, FALSE, TRUE, FALSE, '18:00', '19:00', 20, 11, 4),
    ('Tenis iniciación - Grupo 2', 'Tenis', 'Introducción al tenis en grupos reducidos.',
     DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, FALSE, FALSE, FALSE, FALSE, TRUE, '12:00', '13:00', 4, 12, 5),
    ('Natación iniciación - Grupo 2', 'Natación', 'Aprendizaje de las técnicas básicas de natación.',
     CURRENT_DATE, DATEADD('DAY', 60, CURRENT_DATE),
     TRUE, FALSE, TRUE, FALSE, FALSE, FALSE, '09:00', '10:00', 12, 10, 1),
    ('Iniciación a aquagym - Grupo 2', 'Aquagym', 'Ejercicio suave en el agua.',
     DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, TRUE, FALSE, TRUE, FALSE, FALSE, '12:00', '13:00', 10, 12, 1),
    ('Pilates para mejorar la postura - Grupo 2', 'Pilates', 'Movilidad, postura y fortalecimiento muscular.',
     DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 60, CURRENT_DATE),
     TRUE, FALSE, TRUE, FALSE, FALSE, FALSE, '15:00', '16:00', 15, 11, 4),
    ('Natación adultos - Grupo 1', 'Natación', 'Clases de natación para adultos en grupos reducidos.',
     CURRENT_DATE, DATEADD('DAY', 60, CURRENT_DATE),
     FALSE, FALSE, FALSE, FALSE, TRUE, FALSE, '09:00', '10:00', 4, 10, 1);

-- Cursillo 9 completo, con tres socios en una única lista de espera.
-- Se reutilizan los socios existentes; la espera no genera inscripciones ni recibos.
INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
SELECT m.id, c.id, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)
FROM club_member m CROSS JOIN course c
WHERE c.id = 9 AND m.id IN (1, 2, 3, 4);

INSERT INTO course_waiting_list (member_id, course_id, requested_at)
SELECT 5, id, DATEADD('HOUR', -3, CURRENT_TIMESTAMP)
FROM course WHERE id = 9;

INSERT INTO course_waiting_list (member_id, course_id, requested_at)
SELECT 6, id, DATEADD('HOUR', -2, CURRENT_TIMESTAMP)
FROM course WHERE id = 9;

INSERT INTO course_waiting_list (member_id, course_id, requested_at)
SELECT 7, id, DATEADD('HOUR', -1, CURRENT_TIMESTAMP)
FROM course WHERE id = 9;

-- =========================================================
-- 11. SOCIOS DE PRUEBA - HU 35924
-- =========================================================

-- Menor de edad y familia numerosa (+10 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif)
VALUES ('Socio menor y familia numerosa', '2012-05-15', TRUE, 'ES9721000418455000000000', '11111111H');

-- Adulto sin condiciones especiales (0 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif)
VALUES ('Socio adulto', '1990-04-20', FALSE, 'ES7021000418455000000001', '22222222J');

-- Mayor de 65 años (+5 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif)
VALUES ('Socio mayor', '1950-01-10', FALSE, 'ES4321000418455000000002', '33333333P');

-- Adulto y familia numerosa (+5 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif)
VALUES ('Socio familia numerosa', '1985-08-12', TRUE, 'ES1621000418455000000003', '44444444A');

-- Cursillo de natación completo, con cuatro socios en lista de espera.
INSERT INTO club_member (name, birth_date, large_family, nif) VALUES
                                                                  ('Alba Romero', '1991-04-12', FALSE, '21000001N'),
                                                                  ('Sergio Vega', '1987-07-19', FALSE, '21000002J'),
                                                                  ('Clara Iglesias', '1994-02-08', FALSE, '21000003Z'),
                                                                  ('Diego Castro', '1989-10-21', FALSE, '21000004S'),
                                                                  ('Paula Navarro', '1996-03-14', FALSE, '21000005Q'),
                                                                  ('Andrés Molina', '1990-09-30', FALSE, '21000006V'),
                                                                  ('Nuria Blanco', '1993-11-05', FALSE, '21000007H'),
                                                                  ('Rubén Prieto', '1986-06-17', FALSE, '21000008L');

INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
SELECT m.id, c.id, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)
FROM club_member m CROSS JOIN course c
WHERE c.name = 'Natación adultos - Grupo 1'
  AND m.nif IN ('21000001N', '21000002J', '21000003Z', '21000004S');

INSERT INTO course_waiting_list (member_id, course_id, requested_at)
SELECT m.id, c.id,
       DATEADD('HOUR', CASE m.nif WHEN '21000005Q' THEN -4 WHEN '21000006V' THEN -3
                                  WHEN '21000007H' THEN -2 ELSE -1 END, CURRENT_TIMESTAMP)
FROM club_member m CROSS JOIN course c
WHERE c.name = 'Natación adultos - Grupo 1'
  AND m.nif IN ('21000005Q', '21000006V', '21000007H', '21000008L');

-- Otros cursillos con plazas ocupadas y libres. Pilates - Grupo 2 queda vacío.
INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
SELECT m.id, c.id, CURRENT_DATE, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)
FROM club_member m CROSS JOIN course c
WHERE (c.name = 'Natación iniciación - Grupo 1' AND m.nif IN ('21000001N', '21000002J', '21000003Z'))
   OR (c.name = 'Iniciación a aquagym - Grupo 1' AND m.nif IN ('21000004S', '21000005Q', '21000006V'))
   OR (c.name = 'Pilates para mejorar la postura - Grupo 1' AND m.nif IN ('21000001N', '21000002J', '21000003Z'))
   OR (c.name = 'Fuerza y resistencia funcional' AND m.nif IN ('21000004S', '21000005Q', '21000006V'))
   OR (c.name = 'Natación iniciación - Grupo 2' AND m.nif IN ('21000005Q', '21000006V', '21000007H'))
   OR (c.name = 'Iniciación a aquagym - Grupo 2' AND m.nif IN ('21000001N', '21000002J', '21000003Z'));


-- =========================================================
-- 12. TIPOS DE BONOS DE PRUEBA - HU 35924
-- =========================================================
-- HU 35924 - Tipos de bonos
-- Mismo precio para el mismo numero de usos

INSERT INTO voucher_type
(name, facility_type, price, included_uses)
VALUES
    ('Piscina - 5 usos', 'POOL', 5.00, 5),
    ('Piscina - 10 usos', 'POOL', 9.00, 10),
    ('Piscina - 15 usos', 'POOL', 13.00, 15),

    ('Gimnasio - 5 usos', 'GYM', 5.00, 5),
    ('Gimnasio - 10 usos', 'GYM', 9.00, 10),
    ('Gimnasio - 15 usos', 'GYM', 13.00, 15),

    ('Tenis - 5 usos', 'TENNIS_COURT', 5.00, 5),
    ('Tenis - 10 usos', 'TENNIS_COURT', 9.00, 10),
    ('Tenis - 15 usos', 'TENNIS_COURT', 13.00, 15),

    -- HU 35925 - Vouchers for group facilities
    ('Padel - 5 usos', 'PADEL', 5.00, 5),
    ('Padel - 10 usos', 'PADEL', 9.00, 10),
    ('Padel - 15 usos', 'PADEL', 13.00, 15),

    ('Futbol 7 - 5 usos', 'FOOTBALL', 5.00, 5),
    ('Futbol 7 - 10 usos', 'FOOTBALL', 9.00, 10),
    ('Futbol 7 - 15 usos', 'FOOTBALL', 13.00, 15);

-- =========================================================
-- 13. SOCIOS Y BONOS DE PRUEBA - HU 35925
--
-- Carga pensada para pruebas manuales de reservas.
-- Los socios 1-46 tienen bonos de POOL, GYM, PADEL y FOOTBALL.
-- Los socios 47-50 no tienen bono de FOOTBALL.
-- Los socios 51-52 no tienen ningun bono.
-- El socio 53 tiene su bono de PADEL agotado.
-- El socio 54 conserva un unico uso de FOOTBALL.
-- =========================================================

INSERT INTO club_member (name, birth_date, large_family, nif)
VALUES
    ('Reserva 01 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0001'),
    ('Reserva 02 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0002'),
    ('Reserva 03 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0003'),
    ('Reserva 04 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0004'),
    ('Reserva 05 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0005'),
    ('Reserva 06 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0006'),
    ('Reserva 07 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0007'),
    ('Reserva 08 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0008'),
    ('Reserva 09 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0009'),
    ('Reserva 10 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0010'),
    ('Reserva 11 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0011'),
    ('Reserva 12 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0012'),
    ('Reserva 13 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0013'),
    ('Reserva 14 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0014'),
    ('Reserva 15 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0015'),
    ('Reserva 16 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0016'),
    ('Reserva 17 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0017'),
    ('Reserva 18 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0018'),
    ('Reserva 19 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0019'),
    ('Reserva 20 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0020'),
    ('Reserva 21 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0021'),
    ('Reserva 22 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0022'),
    ('Reserva 23 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0023'),
    ('Reserva 24 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0024'),
    ('Reserva 25 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0025'),
    ('Reserva 26 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0026'),
    ('Reserva 27 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0027'),
    ('Reserva 28 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0028'),
    ('Reserva 29 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0029'),
    ('Reserva 30 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0030'),
    ('Reserva 31 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0031'),
    ('Reserva 32 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0032'),
    ('Reserva 33 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0033'),
    ('Reserva 34 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0034'),
    ('Reserva 35 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0035'),
    ('Reserva 36 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0036'),
    ('Reserva 37 - Sin bonos', '1999-06-15', FALSE, 'RESERVA0037'),
    ('Reserva 38 - Sin bonos', '1999-06-15', FALSE, 'RESERVA0038'),
    ('Reserva 39 - Padel agotado', '1999-06-15', FALSE, 'RESERVA0039'),
    ('Reserva 40 - Futbol un uso', '1999-06-15', FALSE, 'RESERVA0040');


-- Compras de prueba solo de socios RESERVA; nunca se asignan por ID autogenerado.
-- Reserva 01-32: cuatro bonos; 33-36: dos bonos; 37-38: ninguno;
-- Reserva 39: un bono de padel agotado; Reserva 40: uno de futbol casi agotado.
INSERT INTO voucher_purchase (
    member_id, subtotal, quantity_discount_pct, member_discount_pct, total_paid
)
SELECT m.id,
       CASE WHEN m.nif BETWEEN 'RESERVA0001' AND 'RESERVA0032' THEN 20.00
            WHEN m.nif BETWEEN 'RESERVA0033' AND 'RESERVA0036' THEN 10.00
            ELSE 5.00 END AS subtotal,
       CASE WHEN m.nif BETWEEN 'RESERVA0001' AND 'RESERVA0032' THEN 30.00
            WHEN m.nif BETWEEN 'RESERVA0033' AND 'RESERVA0036' THEN 20.00
            ELSE 0.00 END AS quantity_discount_pct,
       0.00 AS member_discount_pct,
       CASE WHEN m.nif BETWEEN 'RESERVA0001' AND 'RESERVA0032' THEN 14.00
            WHEN m.nif BETWEEN 'RESERVA0033' AND 'RESERVA0036' THEN 8.00
            ELSE 5.00 END AS total_paid
FROM club_member m
WHERE m.nif LIKE 'RESERVA%'
  AND m.nif NOT IN ('RESERVA0037', 'RESERVA0038');

-- Se genera un bono por tipo de instalación y socio según las reglas de prueba.
INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price
FROM voucher_purchase vp
         JOIN club_member m ON m.id = vp.member_id
         CROSS JOIN voucher_type vt
WHERE vt.included_uses = 5
  AND ((m.nif BETWEEN 'RESERVA0001' AND 'RESERVA0032'
    AND vt.facility_type IN ('POOL', 'GYM', 'PADEL', 'FOOTBALL'))
    OR (m.nif BETWEEN 'RESERVA0033' AND 'RESERVA0036'
        AND vt.facility_type IN ('POOL', 'PADEL'))
    OR (m.nif = 'RESERVA0039' AND vt.facility_type = 'PADEL')
    OR (m.nif = 'RESERVA0040' AND vt.facility_type = 'FOOTBALL'));

-- Reserva 39: consumir los cinco usos del bono de padel.
INSERT INTO voucher_use (voucher_id, facility_id)
SELECT v.id, f.id
FROM voucher v
         JOIN voucher_purchase vp ON vp.id = v.purchase_id
         JOIN club_member m ON m.id = vp.member_id
         JOIN facility f ON f.type = 'PADEL' AND f.alias = 'padel1'
         CROSS JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3
    UNION ALL SELECT 4 UNION ALL SELECT 5
) units
WHERE m.nif = 'RESERVA0039';

-- Reserva 40: cuatro usos consumidos y uno todavía disponible en fútbol.
INSERT INTO voucher_use (voucher_id, facility_id)
SELECT v.id, f.id
FROM voucher v
         JOIN voucher_purchase vp ON vp.id = v.purchase_id
         JOIN club_member m ON m.id = vp.member_id
         JOIN facility f ON f.type = 'FOOTBALL' AND f.alias = 'futbol7'
         CROSS JOIN (
    SELECT 1 AS n UNION ALL SELECT 2 UNION ALL SELECT 3 UNION ALL SELECT 4
) units
WHERE m.nif = 'RESERVA0040';

COMMIT;