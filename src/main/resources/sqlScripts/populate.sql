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

INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted) VALUES
                                                                        ('Carlos García', '1990-05-12', TRUE, 'ES9121000418450200051332', '12345678Z', TRUE),
                                                                        ('Laura Martínez', '1985-11-23', FALSE, 'ES7620770024003102575766', '87654321X', TRUE),
                                                                        ('Miguel López', '2000-02-15', TRUE, 'ES6000491500051234567892', '23456789D', TRUE),
                                                                        ('Ana Sánchez', '1995-07-30', FALSE, 'ES9420805801101234567891', '34567890V', TRUE),
                                                                        ('David Fernández', '1988-09-10', TRUE, 'ES6621000418401234567891', '45678901H', TRUE),
                                                                        ('Lucía Pérez', '2002-03-18', FALSE, 'ES7100302053091234567895', '56789012J', TRUE),
                                                                        ('Javier Gómez', '1975-12-05', TRUE, 'ES1000492352082414205416', '67890123L', TRUE),
                                                                        ('Marta Ruiz', '1998-06-22', FALSE, 'ES7921000813610123456789', '78901234P', TRUE),
                                                                        ('Pablo Díaz', '1992-01-14', TRUE, 'ES1521000418450200051333', '89012345R', TRUE),
                                                                        ('Elena Moreno', '2001-08-09', FALSE, 'ES4421000418450200051334', '90123456M', TRUE);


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
     50.00, 'RETURNED');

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
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted)
VALUES ('Socio menor y familia numerosa', '2012-05-15', TRUE, 'ES9721000418455000000000', '11111111H', TRUE);

-- Adulto sin condiciones especiales (0 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted)
VALUES ('Socio adulto', '1990-04-20', FALSE, 'ES7021000418455000000001', '22222222J', TRUE);

-- Mayor de 65 años (+5 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted)
VALUES ('Socio mayor', '1950-01-10', FALSE, 'ES4321000418455000000002', '33333333P', TRUE);

-- Adulto y familia numerosa (+5 %)
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted)
VALUES ('Socio familia numerosa', '1985-08-12', TRUE, 'ES1621000418455000000003', '44444444A', TRUE);

-- Cursillo de natación completo, con cuatro socios en lista de espera.
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted) VALUES
    ('Alba Romero', '1991-04-12', FALSE, 'ES7620770024003102000001', '21000001N', TRUE),
    ('Sergio Vega', '1987-07-19', FALSE, 'ES7620770024003102000002', '21000002J', TRUE),
    ('Clara Iglesias', '1994-02-08', FALSE, 'ES7620770024003102000003', '21000003Z', TRUE),
    ('Diego Castro', '1989-10-21', FALSE, 'ES7620770024003102000004', '21000004S', TRUE),
    ('Paula Navarro', '1996-03-14', FALSE, 'ES7620770024003102000005', '21000005Q', TRUE),
    ('Andrés Molina', '1990-09-30', FALSE, 'ES7620770024003102000006', '21000006V', TRUE),
    ('Nuria Blanco', '1993-11-05', FALSE, 'ES7620770024003102000007', '21000007H', TRUE),
    ('Rubén Prieto', '1986-06-17', FALSE, 'ES7620770024003102000008', '21000008L', TRUE);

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

INSERT INTO club_member (name, birth_date, large_family, nif, data_terms_accepted)
VALUES
    ('Reserva 01 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0001', TRUE),
    ('Reserva 02 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0002', TRUE),
    ('Reserva 03 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0003', TRUE),
    ('Reserva 04 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0004', TRUE),
    ('Reserva 05 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0005', TRUE),
    ('Reserva 06 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0006', TRUE),
    ('Reserva 07 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0007', TRUE),
    ('Reserva 08 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0008', TRUE),
    ('Reserva 09 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0009', TRUE),
    ('Reserva 10 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0010', TRUE),
    ('Reserva 11 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0011', TRUE),
    ('Reserva 12 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0012', TRUE),
    ('Reserva 13 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0013', TRUE),
    ('Reserva 14 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0014', TRUE),
    ('Reserva 15 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0015', TRUE),
    ('Reserva 16 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0016', TRUE),
    ('Reserva 17 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0017', TRUE),
    ('Reserva 18 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0018', TRUE),
    ('Reserva 19 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0019', TRUE),
    ('Reserva 20 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0020', TRUE),
    ('Reserva 21 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0021', TRUE),
    ('Reserva 22 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0022', TRUE),
    ('Reserva 23 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0023', TRUE),
    ('Reserva 24 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0024', TRUE),
    ('Reserva 25 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0025', TRUE),
    ('Reserva 26 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0026', TRUE),
    ('Reserva 27 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0027', TRUE),
    ('Reserva 28 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0028', TRUE),
    ('Reserva 29 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0029', TRUE),
    ('Reserva 30 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0030', TRUE),
    ('Reserva 31 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0031', TRUE),
    ('Reserva 32 - Bonos completos', '1999-06-15', FALSE, 'RESERVA0032', TRUE),
    ('Reserva 33 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0033', TRUE),
    ('Reserva 34 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0034', TRUE),
    ('Reserva 35 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0035', TRUE),
    ('Reserva 36 - Sin bono futbol', '1999-06-15', FALSE, 'RESERVA0036', TRUE),
    ('Reserva 37 - Sin bonos', '1999-06-15', FALSE, 'RESERVA0037', TRUE),
    ('Reserva 38 - Sin bonos', '1999-06-15', FALSE, 'RESERVA0038', TRUE),
    ('Reserva 39 - Padel agotado', '1999-06-15', FALSE, 'RESERVA0039', TRUE),
    ('Reserva 40 - Futbol un uso', '1999-06-15', FALSE, 'RESERVA0040', TRUE);
UPDATE club_member SET iban = CONCAT('ES912100041845020000', SUBSTRING(nif, 8))
WHERE nif BETWEEN 'RESERVA0001' AND 'RESERVA0040';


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

-- =========================================================
-- 13. VENTAS DE BONOS DE EJEMPLO (ÚLTIMO AÑO) - HU 35924
--
-- Compras repartidas a lo largo de los últimos 12 meses,
-- con bonos de piscina, gimnasio y tenis de 5, 10 y 15 usos.
--
-- Criterios de consistencia:
-- - unit_price = precio vigente del voucher_type.
-- - subtotal = suma de unit_price de los bonos de la compra.
-- - quantity_discount_pct: 0 % con 1 bono, 5 % con 2-3 bonos
--   y 10 % con 4 o más bonos.
-- - member_discount_pct: 5 % por familia numerosa y 5 % por
--   menor de 18 / mayor de 65 años (acumulables).
-- - total_paid = subtotal * (1 - dto. cantidad) * (1 - dto. socio),
--   redondeado a 2 decimales (siempre <= subtotal).
--
-- Se asume voucher_purchase / voucher vacías antes de esta
-- sección: los ids de compra (1..N) se asignan en orden.
-- No se registran usos (voucher_use).
-- =========================================================
INSERT INTO voucher_purchase
(member_id, purchased_at, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
VALUES
    (2, DATEADD('MINUTE', 615, DATEADD('DAY', -350, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 0.00, 9.00), -- #1 Laura Martínez
    (11, DATEADD('MINUTE', 1120, DATEADD('DAY', -337, CAST(CURRENT_DATE AS TIMESTAMP))), 5.00, 0.00, 10.00, 4.50), -- #2 Socio menor y familia numerosa
    (5, DATEADD('MINUTE', 545, DATEADD('DAY', -322, CAST(CURRENT_DATE AS TIMESTAMP))), 26.00, 5.00, 5.00, 23.47), -- #3 David Fernández
    (8, DATEADD('MINUTE', 1160, DATEADD('DAY', -310, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 0.00, 9.00), -- #4 Marta Ruiz
    (13, DATEADD('MINUTE', 720, DATEADD('DAY', -295, CAST(CURRENT_DATE AS TIMESTAMP))), 18.00, 5.00, 5.00, 16.25), -- #5 Socio mayor
    (1, DATEADD('MINUTE', 1050, DATEADD('DAY', -280, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 5.00, 8.55), -- #6 Carlos García
    (9, DATEADD('MINUTE', 670, DATEADD('DAY', -265, CAST(CURRENT_DATE AS TIMESTAMP))), 10.00, 5.00, 5.00, 9.03), -- #7 Pablo Díaz
    (14, DATEADD('MINUTE', 645, DATEADD('DAY', -250, CAST(CURRENT_DATE AS TIMESTAMP))), 13.00, 0.00, 5.00, 12.35), -- #8 Socio familia numerosa
    (4, DATEADD('MINUTE', 985, DATEADD('DAY', -235, CAST(CURRENT_DATE AS TIMESTAMP))), 24.00, 10.00, 0.00, 21.60), -- #9 Ana Sánchez
    (6, DATEADD('MINUTE', 530, DATEADD('DAY', -220, CAST(CURRENT_DATE AS TIMESTAMP))), 13.00, 0.00, 0.00, 13.00), -- #10 Lucía Pérez
    (12, DATEADD('MINUTE', 815, DATEADD('DAY', -205, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 0.00, 9.00), -- #11 Socio adulto
    (7, DATEADD('MINUTE', 1085, DATEADD('DAY', -190, CAST(CURRENT_DATE AS TIMESTAMP))), 26.00, 5.00, 5.00, 23.47), -- #12 Javier Gómez
    (3, DATEADD('MINUTE', 620, DATEADD('DAY', -175, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 5.00, 8.55), -- #13 Miguel López
    (10, DATEADD('MINUTE', 1185, DATEADD('DAY', -160, CAST(CURRENT_DATE AS TIMESTAMP))), 15.00, 5.00, 0.00, 14.25), -- #14 Elena Moreno
    (11, DATEADD('MINUTE', 570, DATEADD('DAY', -145, CAST(CURRENT_DATE AS TIMESTAMP))), 5.00, 0.00, 10.00, 4.50), -- #15 Socio menor y familia numerosa
    (2, DATEADD('MINUTE', 1030, DATEADD('DAY', -130, CAST(CURRENT_DATE AS TIMESTAMP))), 13.00, 0.00, 0.00, 13.00), -- #16 Laura Martínez
    (13, DATEADD('MINUTE', 735, DATEADD('DAY', -115, CAST(CURRENT_DATE AS TIMESTAMP))), 31.00, 5.00, 5.00, 27.98), -- #17 Socio mayor
    (5, DATEADD('MINUTE', 715, DATEADD('DAY', -100, CAST(CURRENT_DATE AS TIMESTAMP))), 5.00, 0.00, 5.00, 4.75), -- #18 David Fernández
    (8, DATEADD('MINUTE', 1110, DATEADD('DAY', -85, CAST(CURRENT_DATE AS TIMESTAMP))), 18.00, 5.00, 0.00, 17.10), -- #19 Marta Ruiz
    (14, DATEADD('MINUTE', 600, DATEADD('DAY', -70, CAST(CURRENT_DATE AS TIMESTAMP))), 18.00, 5.00, 5.00, 16.25), -- #20 Socio familia numerosa
    (1, DATEADD('MINUTE', 580, DATEADD('DAY', -55, CAST(CURRENT_DATE AS TIMESTAMP))), 52.00, 10.00, 5.00, 44.46), -- #21 Carlos García
    (12, DATEADD('MINUTE', 1010, DATEADD('DAY', -45, CAST(CURRENT_DATE AS TIMESTAMP))), 5.00, 0.00, 0.00, 5.00), -- #22 Socio adulto
    (9, DATEADD('MINUTE', 1150, DATEADD('DAY', -35, CAST(CURRENT_DATE AS TIMESTAMP))), 18.00, 5.00, 5.00, 16.25), -- #23 Pablo Díaz
    (6, DATEADD('MINUTE', 765, DATEADD('DAY', -28, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 0.00, 9.00), -- #24 Lucía Pérez
    (4, DATEADD('MINUTE', 1075, DATEADD('DAY', -21, CAST(CURRENT_DATE AS TIMESTAMP))), 26.00, 5.00, 0.00, 24.70), -- #25 Ana Sánchez
    (7, DATEADD('MINUTE', 635, DATEADD('DAY', -15, CAST(CURRENT_DATE AS TIMESTAMP))), 5.00, 0.00, 5.00, 4.75), -- #26 Javier Gómez
    (13, DATEADD('MINUTE', 1095, DATEADD('DAY', -10, CAST(CURRENT_DATE AS TIMESTAMP))), 27.00, 5.00, 5.00, 24.37), -- #27 Socio mayor
    (10, DATEADD('MINUTE', 685, DATEADD('DAY', -7, CAST(CURRENT_DATE AS TIMESTAMP))), 9.00, 0.00, 0.00, 9.00), -- #28 Elena Moreno
    (3, DATEADD('MINUTE', 965, DATEADD('DAY', -4, CAST(CURRENT_DATE AS TIMESTAMP))), 13.00, 0.00, 5.00, 12.35), -- #29 Miguel López
    (11, DATEADD('MINUTE', 830, DATEADD('DAY', -1, CAST(CURRENT_DATE AS TIMESTAMP))), 18.00, 5.00, 10.00, 15.39); -- #30 Socio menor y familia numerosa

INSERT INTO voucher
(purchase_id, voucher_type_id, unit_price)
VALUES
    (1, 2, 9.00), -- Piscina - 10 usos
    (2, 1, 5.00), -- Piscina - 5 usos
    (3, 6, 13.00), -- Gimnasio - 15 usos
    (3, 3, 13.00), -- Piscina - 15 usos
    (4, 8, 9.00), -- Tenis - 10 usos
    (5, 2, 9.00), -- Piscina - 10 usos
    (5, 2, 9.00), -- Piscina - 10 usos
    (6, 5, 9.00), -- Gimnasio - 10 usos
    (7, 7, 5.00), -- Tenis - 5 usos
    (7, 4, 5.00), -- Gimnasio - 5 usos
    (8, 3, 13.00), -- Piscina - 15 usos
    (9, 1, 5.00), -- Piscina - 5 usos
    (9, 4, 5.00), -- Gimnasio - 5 usos
    (9, 7, 5.00), -- Tenis - 5 usos
    (9, 2, 9.00), -- Piscina - 10 usos
    (10, 9, 13.00), -- Tenis - 15 usos
    (11, 5, 9.00), -- Gimnasio - 10 usos
    (12, 3, 13.00), -- Piscina - 15 usos
    (12, 6, 13.00), -- Gimnasio - 15 usos
    (13, 8, 9.00), -- Tenis - 10 usos
    (14, 1, 5.00), -- Piscina - 5 usos
    (14, 1, 5.00), -- Piscina - 5 usos
    (14, 4, 5.00), -- Gimnasio - 5 usos
    (15, 4, 5.00), -- Gimnasio - 5 usos
    (16, 3, 13.00), -- Piscina - 15 usos
    (17, 6, 13.00), -- Gimnasio - 15 usos
    (17, 5, 9.00), -- Gimnasio - 10 usos
    (17, 2, 9.00), -- Piscina - 10 usos
    (18, 7, 5.00), -- Tenis - 5 usos
    (19, 2, 9.00), -- Piscina - 10 usos
    (19, 5, 9.00), -- Gimnasio - 10 usos
    (20, 9, 13.00), -- Tenis - 15 usos
    (20, 1, 5.00), -- Piscina - 5 usos
    (21, 3, 13.00), -- Piscina - 15 usos
    (21, 3, 13.00), -- Piscina - 15 usos
    (21, 6, 13.00), -- Gimnasio - 15 usos
    (21, 9, 13.00), -- Tenis - 15 usos
    (22, 4, 5.00), -- Gimnasio - 5 usos
    (23, 8, 9.00), -- Tenis - 10 usos
    (23, 2, 9.00), -- Piscina - 10 usos
    (24, 5, 9.00), -- Gimnasio - 10 usos
    (25, 3, 13.00), -- Piscina - 15 usos
    (25, 6, 13.00), -- Gimnasio - 15 usos
    (26, 1, 5.00), -- Piscina - 5 usos
    (27, 7, 5.00), -- Tenis - 5 usos
    (27, 8, 9.00), -- Tenis - 10 usos
    (27, 9, 13.00), -- Tenis - 15 usos
    (28, 2, 9.00), -- Piscina - 10 usos
    (29, 6, 13.00), -- Gimnasio - 15 usos
    (30, 5, 9.00), -- Gimnasio - 10 usos
    (30, 2, 9.00); -- Piscina - 10 usos


INSERT INTO employee
(name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES
    ('Bruno Martin', 'DATA_MANAGER', TRUE, 22, 11, NULL);

COMMIT;

-- =========================================================
-- 14. USOS DE BONOS DE EJEMPLO (ÚLTIMO AÑO)
--
-- Usos repartidos a lo largo de los últimos 12 meses, siempre
-- relativos a la fecha de ejecución (CURRENT_DATE).
--
-- Reglas de negocio respetadas:
-- - Solo se usan bonos que existen (voucher_id 1..50, los
--   creados en la sección 13).
-- - Cada uso es posterior a la compra del bono (al menos 2 días
--   después) y anterior a hoy.
-- - La instalación coincide con el tipo del bono: piscina ->
--   Piscina Interior/Exterior, gimnasio -> Gimnasio Principal,
--   tenis -> Pista de Tenis 1/2.
-- - Ningún bono se usa más veces que sus usos incluidos
--   (included_uses); hay bonos sin usar, a medias y agotados.
-- - Horario de apertura: lunes a sábado, 08:00-20:00. Los usos
--   son entre las 08:00 y las 19:30, y si el día resultante cae
--   en domingo se retrasa al sábado anterior.
-- - Un mismo socio no tiene dos usos en días consecutivos ni en
--   el mismo día, y no se supera el aforo de ninguna instalación.
--
-- Se asume voucher_use vacía y los voucher con ids 1..50 de la
-- sección 13. Columnas de t: v = bono, f = instalación,
-- d = días atrás, m = minuto del día (8:00 = 480).
-- =========================================================
INSERT INTO voucher_use (voucher_id, facility_id, used_at)
SELECT t.v,
       t.f,
       DATEADD('MINUTE', t.m,
               DATEADD('DAY',
                       -(t.d + CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM DATEADD('DAY', -t.d, CURRENT_DATE)) = 7
                                        THEN 1 ELSE 0 END),
                       CAST(CURRENT_DATE AS TIMESTAMP)))
FROM (VALUES
          -- Bono 1: Piscina - 10 usos (compra #1), 10/10 usos
          (1, 2, 337, 1050), -- Piscina Exterior, 17:30
          (1, 1, 319, 720), -- Piscina Interior, 12:00
          (1, 2, 270, 630), -- Piscina Exterior, 10:30
          (1, 2, 235, 750), -- Piscina Exterior, 12:30
          (1, 2, 172, 870), -- Piscina Exterior, 14:30
          (1, 2, 167, 1050), -- Piscina Exterior, 17:30
          (1, 2, 147, 720), -- Piscina Exterior, 12:00
          (1, 1, 132, 1080), -- Piscina Interior, 18:00
          (1, 1, 90, 1050), -- Piscina Interior, 17:30
          (1, 2, 28, 540), -- Piscina Exterior, 09:00
          -- Bono 2: Piscina - 5 usos (compra #2), 5/5 usos
          (2, 2, 339, 1020), -- Piscina Exterior, 17:00
          (2, 2, 281, 930), -- Piscina Exterior, 15:30
          (2, 1, 278, 960), -- Piscina Interior, 16:00
          (2, 1, 131, 1050), -- Piscina Interior, 17:30
          (2, 1, 46, 1140), -- Piscina Interior, 19:00
          -- Bono 3: Gimnasio - 15 usos (compra #3), 15/15 usos
          (3, 4, 327, 930), -- Gimnasio Principal, 15:30
          (3, 4, 316, 930), -- Gimnasio Principal, 15:30
          (3, 4, 288, 960), -- Gimnasio Principal, 16:00
          (3, 4, 277, 870), -- Gimnasio Principal, 14:30
          (3, 4, 273, 510), -- Gimnasio Principal, 08:30
          (3, 4, 266, 960), -- Gimnasio Principal, 16:00
          (3, 4, 244, 1020), -- Gimnasio Principal, 17:00
          (3, 4, 239, 540), -- Gimnasio Principal, 09:00
          (3, 4, 215, 840), -- Gimnasio Principal, 14:00
          (3, 4, 189, 1020), -- Gimnasio Principal, 17:00
          (3, 4, 172, 930), -- Gimnasio Principal, 15:30
          (3, 4, 163, 990), -- Gimnasio Principal, 16:30
          (3, 4, 143, 720), -- Gimnasio Principal, 12:00
          (3, 4, 74, 630), -- Gimnasio Principal, 10:30
          (3, 4, 52, 480), -- Gimnasio Principal, 08:00
          -- Bono 4: Piscina - 15 usos (compra #3), 15/15 usos
          (4, 2, 312, 480), -- Piscina Exterior, 08:00
          (4, 2, 297, 1020), -- Piscina Exterior, 17:00
          (4, 2, 295, 1050), -- Piscina Exterior, 17:30
          (4, 2, 281, 540), -- Piscina Exterior, 09:00
          (4, 2, 258, 690), -- Piscina Exterior, 11:30
          (4, 1, 197, 780), -- Piscina Interior, 13:00
          (4, 2, 182, 630), -- Piscina Exterior, 10:30
          (4, 2, 161, 1020), -- Piscina Exterior, 17:00
          (4, 1, 158, 1110), -- Piscina Interior, 18:30
          (4, 2, 131, 1020), -- Piscina Exterior, 17:00
          (4, 1, 90, 510), -- Piscina Interior, 08:30
          (4, 2, 86, 1020), -- Piscina Exterior, 17:00
          (4, 1, 82, 570), -- Piscina Interior, 09:30
          (4, 2, 14, 510), -- Piscina Exterior, 08:30
          (4, 2, 12, 1020), -- Piscina Exterior, 17:00
          -- Bono 5: Tenis - 10 usos (compra #4), 10/10 usos
          (5, 5, 309, 750), -- Pista de Tenis 1, 12:30
          (5, 6, 205, 540), -- Pista de Tenis 2, 09:00
          (5, 5, 203, 960), -- Pista de Tenis 1, 16:00
          (5, 6, 188, 930), -- Pista de Tenis 2, 15:30
          (5, 6, 170, 960), -- Pista de Tenis 2, 16:00
          (5, 5, 148, 1020), -- Pista de Tenis 1, 17:00
          (5, 6, 69, 630), -- Pista de Tenis 2, 10:30
          (5, 5, 61, 630), -- Pista de Tenis 1, 10:30
          (5, 6, 56, 570), -- Pista de Tenis 2, 09:30
          (5, 6, 21, 900), -- Pista de Tenis 2, 15:00
          -- Bono 6: Piscina - 10 usos (compra #5), 10/10 usos
          (6, 1, 297, 600), -- Piscina Interior, 10:00
          (6, 1, 289, 510), -- Piscina Interior, 08:30
          (6, 2, 244, 900), -- Piscina Exterior, 15:00
          (6, 1, 116, 570), -- Piscina Interior, 09:30
          (6, 1, 113, 750), -- Piscina Interior, 12:30
          (6, 2, 109, 540), -- Piscina Exterior, 09:00
          (6, 1, 104, 540), -- Piscina Interior, 09:00
          (6, 1, 32, 990), -- Piscina Interior, 16:30
          (6, 1, 27, 510), -- Piscina Interior, 08:30
          (6, 1, 13, 780), -- Piscina Interior, 13:00
          -- Bono 7: Piscina - 10 usos (compra #5), 10/10 usos
          (7, 2, 260, 1080), -- Piscina Exterior, 18:00
          (7, 1, 239, 1080), -- Piscina Interior, 18:00
          (7, 2, 150, 1050), -- Piscina Exterior, 17:30
          (7, 1, 137, 1080), -- Piscina Interior, 18:00
          (7, 2, 111, 540), -- Piscina Exterior, 09:00
          (7, 2, 96, 510), -- Piscina Exterior, 08:30
          (7, 1, 55, 570), -- Piscina Interior, 09:30
          (7, 1, 46, 480), -- Piscina Interior, 08:00
          (7, 1, 35, 720), -- Piscina Interior, 12:00
          (7, 1, 6, 900), -- Piscina Interior, 15:00
          -- Bono 8: Gimnasio - 10 usos (compra #6), 10/10 usos
          (8, 4, 230, 690), -- Gimnasio Principal, 11:30
          (8, 4, 226, 540), -- Gimnasio Principal, 09:00
          (8, 4, 206, 1020), -- Gimnasio Principal, 17:00
          (8, 4, 172, 840), -- Gimnasio Principal, 14:00
          (8, 4, 157, 1080), -- Gimnasio Principal, 18:00
          (8, 4, 56, 720), -- Gimnasio Principal, 12:00
          (8, 4, 47, 570), -- Gimnasio Principal, 09:30
          (8, 4, 34, 960), -- Gimnasio Principal, 16:00
          (8, 4, 18, 930), -- Gimnasio Principal, 15:30
          (8, 4, 2, 690), -- Gimnasio Principal, 11:30
          -- Bono 9: Tenis - 5 usos (compra #7), 5/5 usos
          (9, 5, 227, 1050), -- Pista de Tenis 1, 17:30
          (9, 5, 183, 780), -- Pista de Tenis 1, 13:00
          (9, 6, 170, 750), -- Pista de Tenis 2, 12:30
          (9, 6, 139, 1110), -- Pista de Tenis 2, 18:30
          (9, 6, 67, 810), -- Pista de Tenis 2, 13:30
          -- Bono 10: Gimnasio - 5 usos (compra #7), 5/5 usos
          (10, 4, 263, 540), -- Gimnasio Principal, 09:00
          (10, 4, 192, 810), -- Gimnasio Principal, 13:30
          (10, 4, 168, 810), -- Gimnasio Principal, 13:30
          (10, 4, 121, 720), -- Gimnasio Principal, 12:00
          (10, 4, 64, 510), -- Gimnasio Principal, 08:30
          -- Bono 11: Piscina - 15 usos (compra #8), 15/15 usos
          (11, 1, 248, 480), -- Piscina Interior, 08:00
          (11, 2, 245, 1050), -- Piscina Exterior, 17:30
          (11, 2, 243, 930), -- Piscina Exterior, 15:30
          (11, 2, 241, 870), -- Piscina Exterior, 14:30
          (11, 2, 228, 990), -- Piscina Exterior, 16:30
          (11, 2, 222, 570), -- Piscina Exterior, 09:30
          (11, 1, 153, 1110), -- Piscina Interior, 18:30
          (11, 1, 141, 750), -- Piscina Interior, 12:30
          (11, 1, 93, 510), -- Piscina Interior, 08:30
          (11, 1, 70, 990), -- Piscina Interior, 16:30
          (11, 1, 48, 780), -- Piscina Interior, 13:00
          (11, 2, 41, 900), -- Piscina Exterior, 15:00
          (11, 2, 36, 480), -- Piscina Exterior, 08:00
          (11, 1, 31, 630), -- Piscina Interior, 10:30
          (11, 2, 17, 990), -- Piscina Exterior, 16:30
          -- Bono 12: Piscina - 5 usos (compra #9), 5/5 usos
          (12, 1, 181, 1020), -- Piscina Interior, 17:00
          (12, 2, 176, 780), -- Piscina Exterior, 13:00
          (12, 2, 164, 1140), -- Piscina Exterior, 19:00
          (12, 2, 86, 1050), -- Piscina Exterior, 17:30
          (12, 2, 15, 1020), -- Piscina Exterior, 17:00
          -- Bono 14: Tenis - 5 usos (compra #9), 5/5 usos
          (14, 6, 149, 990), -- Pista de Tenis 2, 16:30
          (14, 5, 92, 900), -- Pista de Tenis 1, 15:00
          (14, 5, 76, 1110), -- Pista de Tenis 1, 18:30
          (14, 5, 56, 960), -- Pista de Tenis 1, 16:00
          (14, 5, 37, 1050), -- Pista de Tenis 1, 17:30
          -- Bono 15: Piscina - 10 usos (compra #9), 10/10 usos
          (15, 1, 231, 1080), -- Piscina Interior, 18:00
          (15, 1, 221, 990), -- Piscina Interior, 16:30
          (15, 2, 194, 990), -- Piscina Exterior, 16:30
          (15, 2, 118, 1050), -- Piscina Exterior, 17:30
          (15, 1, 54, 780), -- Piscina Interior, 13:00
          (15, 2, 50, 570), -- Piscina Exterior, 09:30
          (15, 2, 44, 720), -- Piscina Exterior, 12:00
          (15, 2, 22, 540), -- Piscina Exterior, 09:00
          (15, 2, 7, 510), -- Piscina Exterior, 08:30
          (15, 1, 1, 480), -- Piscina Interior, 08:00
          -- Bono 16: Tenis - 15 usos (compra #10), 15/15 usos
          (16, 6, 237, 780), -- Pista de Tenis 2, 13:00
          (16, 5, 209, 540), -- Pista de Tenis 1, 09:00
          (16, 5, 185, 900), -- Pista de Tenis 1, 15:00
          (16, 5, 176, 1080), -- Pista de Tenis 1, 18:00
          (16, 6, 174, 1110), -- Pista de Tenis 2, 18:30
          (16, 5, 160, 1050), -- Pista de Tenis 1, 17:30
          (16, 5, 113, 1050), -- Pista de Tenis 1, 17:30
          (16, 6, 94, 1020), -- Pista de Tenis 2, 17:00
          (16, 5, 86, 960), -- Pista de Tenis 1, 16:00
          (16, 5, 77, 540), -- Pista de Tenis 1, 09:00
          (16, 6, 72, 990), -- Pista de Tenis 2, 16:30
          (16, 6, 36, 930), -- Pista de Tenis 2, 15:30
          (16, 5, 25, 990), -- Pista de Tenis 1, 16:30
          (16, 6, 16, 690), -- Pista de Tenis 2, 11:30
          (16, 6, 11, 630), -- Pista de Tenis 2, 10:30
          -- Bono 17: Gimnasio - 10 usos (compra #11), 10/10 usos
          (17, 4, 224, 1080), -- Gimnasio Principal, 18:00
          (17, 4, 197, 780), -- Gimnasio Principal, 13:00
          (17, 4, 189, 570), -- Gimnasio Principal, 09:30
          (17, 4, 183, 900), -- Gimnasio Principal, 15:00
          (17, 4, 172, 1050), -- Gimnasio Principal, 17:30
          (17, 4, 141, 810), -- Gimnasio Principal, 13:30
          (17, 4, 97, 1050), -- Gimnasio Principal, 17:30
          (17, 4, 82, 570), -- Gimnasio Principal, 09:30
          (17, 4, 68, 960), -- Gimnasio Principal, 16:00
          (17, 4, 19, 720), -- Gimnasio Principal, 12:00
          -- Bono 18: Piscina - 15 usos (compra #12), 15/15 usos
          (18, 1, 212, 570), -- Piscina Interior, 09:30
          (18, 1, 203, 570), -- Piscina Interior, 09:30
          (18, 1, 186, 540), -- Piscina Interior, 09:00
          (18, 1, 156, 840), -- Piscina Interior, 14:00
          (18, 1, 153, 1020), -- Piscina Interior, 17:00
          (18, 1, 124, 690), -- Piscina Interior, 11:30
          (18, 2, 113, 750), -- Piscina Exterior, 12:30
          (18, 2, 108, 780), -- Piscina Exterior, 13:00
          (18, 2, 104, 510), -- Piscina Exterior, 08:30
          (18, 1, 82, 1050), -- Piscina Interior, 17:30
          (18, 2, 65, 810), -- Piscina Exterior, 13:30
          (18, 1, 55, 660), -- Piscina Interior, 11:00
          (18, 2, 38, 570), -- Piscina Exterior, 09:30
          (18, 2, 25, 810), -- Piscina Exterior, 13:30
          (18, 2, 18, 570), -- Piscina Exterior, 09:30
          -- Bono 19: Gimnasio - 15 usos (compra #12), 11/15 usos
          (19, 4, 198, 510), -- Gimnasio Principal, 08:30
          (19, 4, 160, 1020), -- Gimnasio Principal, 17:00
          (19, 4, 138, 1080), -- Gimnasio Principal, 18:00
          (19, 4, 131, 660), -- Gimnasio Principal, 11:00
          (19, 4, 99, 750), -- Gimnasio Principal, 12:30
          (19, 4, 93, 510), -- Gimnasio Principal, 08:30
          (19, 4, 88, 1050), -- Gimnasio Principal, 17:30
          (19, 4, 85, 1110), -- Gimnasio Principal, 18:30
          (19, 4, 67, 870), -- Gimnasio Principal, 14:30
          (19, 4, 32, 780), -- Gimnasio Principal, 13:00
          (19, 4, 16, 570), -- Gimnasio Principal, 09:30
          -- Bono 20: Tenis - 10 usos (compra #13), 10/10 usos
          (20, 6, 167, 1080), -- Pista de Tenis 2, 18:00
          (20, 6, 155, 750), -- Pista de Tenis 2, 12:30
          (20, 5, 139, 1080), -- Pista de Tenis 1, 18:00
          (20, 6, 131, 660), -- Pista de Tenis 2, 11:00
          (20, 5, 119, 990), -- Pista de Tenis 1, 16:30
          (20, 5, 80, 960), -- Pista de Tenis 1, 16:00
          (20, 5, 54, 630), -- Pista de Tenis 1, 10:30
          (20, 5, 43, 540), -- Pista de Tenis 1, 09:00
          (20, 6, 37, 780), -- Pista de Tenis 2, 13:00
          (20, 6, 5, 1050), -- Pista de Tenis 2, 17:30
          -- Bono 21: Piscina - 5 usos (compra #14), 5/5 usos
          (21, 2, 176, 480), -- Piscina Exterior, 08:00
          (21, 1, 146, 930), -- Piscina Interior, 15:30
          (21, 1, 95, 990), -- Piscina Interior, 16:30
          (21, 2, 83, 840), -- Piscina Exterior, 14:00
          (21, 1, 10, 720), -- Piscina Interior, 12:00
          -- Bono 24: Gimnasio - 5 usos (compra #15), 5/5 usos
          (24, 4, 100, 780), -- Gimnasio Principal, 13:00
          (24, 4, 91, 1110), -- Gimnasio Principal, 18:30
          (24, 4, 78, 540), -- Gimnasio Principal, 09:00
          (24, 4, 59, 1080), -- Gimnasio Principal, 18:00
          (24, 4, 42, 1110), -- Gimnasio Principal, 18:30
          -- Bono 25: Piscina - 15 usos (compra #16), 9/15 usos
          (25, 1, 144, 1140), -- Piscina Interior, 19:00
          (25, 2, 114, 750), -- Piscina Exterior, 12:30
          (25, 2, 104, 1020), -- Piscina Exterior, 17:00
          (25, 2, 94, 960), -- Piscina Exterior, 16:00
          (25, 1, 81, 570), -- Piscina Interior, 09:30
          (25, 1, 60, 480), -- Piscina Interior, 08:00
          (25, 1, 48, 1080), -- Piscina Interior, 18:00
          (25, 1, 39, 1110), -- Piscina Interior, 18:30
          (25, 2, 9, 810), -- Piscina Exterior, 13:30
          -- Bono 26: Gimnasio - 15 usos (compra #17), 15/15 usos
          (26, 4, 125, 1110), -- Gimnasio Principal, 18:30
          (26, 4, 107, 810), -- Gimnasio Principal, 13:30
          (26, 4, 101, 480), -- Gimnasio Principal, 08:00
          (26, 4, 98, 840), -- Gimnasio Principal, 14:00
          (26, 4, 88, 720), -- Gimnasio Principal, 12:00
          (26, 4, 72, 990), -- Gimnasio Principal, 16:30
          (26, 4, 65, 930), -- Gimnasio Principal, 15:30
          (26, 4, 62, 900), -- Gimnasio Principal, 15:00
          (26, 4, 57, 840), -- Gimnasio Principal, 14:00
          (26, 4, 48, 960), -- Gimnasio Principal, 16:00
          (26, 4, 38, 540), -- Gimnasio Principal, 09:00
          (26, 4, 30, 1110), -- Gimnasio Principal, 18:30
          (26, 4, 21, 1110), -- Gimnasio Principal, 18:30
          (26, 4, 16, 540), -- Gimnasio Principal, 09:00
          (26, 4, 2, 780), -- Gimnasio Principal, 13:00
          -- Bono 27: Gimnasio - 10 usos (compra #17), 10/10 usos
          (27, 4, 142, 750), -- Gimnasio Principal, 12:30
          (27, 4, 140, 1050), -- Gimnasio Principal, 17:30
          (27, 4, 135, 990), -- Gimnasio Principal, 16:30
          (27, 4, 122, 690), -- Gimnasio Principal, 11:30
          (27, 4, 80, 750), -- Gimnasio Principal, 12:30
          (27, 4, 76, 570), -- Gimnasio Principal, 09:30
          (27, 4, 70, 990), -- Gimnasio Principal, 16:30
          (27, 4, 50, 1020), -- Gimnasio Principal, 17:00
          (27, 4, 41, 600), -- Gimnasio Principal, 10:00
          (27, 4, 9, 750), -- Gimnasio Principal, 12:30
          -- Bono 28: Piscina - 10 usos (compra #17), 10/10 usos
          (28, 2, 131, 510), -- Piscina Exterior, 08:30
          (28, 1, 127, 600), -- Piscina Interior, 10:00
          (28, 1, 94, 1080), -- Piscina Interior, 18:00
          (28, 2, 91, 1140), -- Piscina Exterior, 19:00
          (28, 2, 85, 480), -- Piscina Exterior, 08:00
          (28, 2, 74, 1050), -- Piscina Exterior, 17:30
          (28, 1, 67, 960), -- Piscina Interior, 16:00
          (28, 1, 52, 660), -- Piscina Interior, 11:00
          (28, 1, 25, 480), -- Piscina Interior, 08:00
          (28, 1, 23, 690), -- Piscina Interior, 11:30
          -- Bono 29: Tenis - 5 usos (compra #18), 4/5 usos
          (29, 5, 101, 660), -- Pista de Tenis 1, 11:00
          (29, 5, 62, 930), -- Pista de Tenis 1, 15:30
          (29, 5, 31, 870), -- Pista de Tenis 1, 14:30
          (29, 5, 5, 1050), -- Pista de Tenis 1, 17:30
          -- Bono 30: Piscina - 10 usos (compra #19), 10/10 usos
          (30, 1, 116, 840), -- Piscina Interior, 14:00
          (30, 1, 114, 630), -- Piscina Interior, 10:30
          (30, 2, 103, 480), -- Piscina Exterior, 08:00
          (30, 1, 98, 750), -- Piscina Interior, 12:30
          (30, 2, 85, 1140), -- Piscina Exterior, 19:00
          (30, 1, 76, 1020), -- Piscina Interior, 17:00
          (30, 1, 47, 930), -- Piscina Interior, 15:30
          (30, 1, 14, 780), -- Piscina Interior, 13:00
          (30, 2, 10, 480), -- Piscina Exterior, 08:00
          (30, 2, 5, 600), -- Piscina Exterior, 10:00
          -- Bono 31: Gimnasio - 10 usos (compra #19), 4/10 usos
          (31, 4, 71, 900), -- Gimnasio Principal, 15:00
          (31, 4, 65, 930), -- Gimnasio Principal, 15:30
          (31, 4, 36, 1050), -- Gimnasio Principal, 17:30
          (31, 4, 34, 540), -- Gimnasio Principal, 09:00
          -- Bono 32: Tenis - 15 usos (compra #20), 6/15 usos
          (32, 5, 96, 570), -- Pista de Tenis 1, 09:30
          (32, 5, 62, 690), -- Pista de Tenis 1, 11:30
          (32, 5, 39, 750), -- Pista de Tenis 1, 12:30
          (32, 6, 34, 630), -- Pista de Tenis 2, 10:30
          (32, 6, 13, 1020), -- Pista de Tenis 2, 17:00
          (32, 6, 9, 540), -- Pista de Tenis 2, 09:00
          -- Bono 33: Piscina - 5 usos (compra #20), 5/5 usos
          (33, 2, 79, 1110), -- Piscina Exterior, 18:30
          (33, 2, 76, 480), -- Piscina Exterior, 08:00
          (33, 1, 72, 810), -- Piscina Interior, 13:30
          (33, 2, 45, 1080), -- Piscina Exterior, 18:00
          (33, 2, 43, 540), -- Piscina Exterior, 09:00
          -- Bono 34: Piscina - 15 usos (compra #21), 6/15 usos
          (34, 2, 82, 1080), -- Piscina Exterior, 18:00
          (34, 2, 70, 1020), -- Piscina Exterior, 17:00
          (34, 1, 37, 540), -- Piscina Interior, 09:00
          (34, 2, 31, 630), -- Piscina Exterior, 10:30
          (34, 2, 13, 960), -- Piscina Exterior, 16:00
          (34, 2, 8, 1020), -- Piscina Exterior, 17:00
          -- Bono 35: Piscina - 15 usos (compra #21), 8/15 usos
          (35, 2, 84, 810), -- Piscina Exterior, 13:30
          (35, 1, 79, 990), -- Piscina Interior, 16:30
          (35, 2, 77, 810), -- Piscina Exterior, 13:30
          (35, 1, 67, 750), -- Piscina Interior, 12:30
          (35, 1, 61, 1140), -- Piscina Interior, 19:00
          (35, 1, 49, 1020), -- Piscina Interior, 17:00
          (35, 1, 44, 1020), -- Piscina Interior, 17:00
          (35, 1, 25, 990), -- Piscina Interior, 16:30
          -- Bono 36: Gimnasio - 15 usos (compra #21), 3/15 usos
          (36, 4, 65, 510), -- Gimnasio Principal, 08:30
          (36, 4, 42, 510), -- Gimnasio Principal, 08:30
          (36, 4, 16, 1050), -- Gimnasio Principal, 17:30
          -- Bono 38: Gimnasio - 5 usos (compra #22), 4/5 usos
          (38, 4, 53, 1080), -- Gimnasio Principal, 18:00
          (38, 4, 43, 1080), -- Gimnasio Principal, 18:00
          (38, 4, 35, 720), -- Gimnasio Principal, 12:00
          (38, 4, 9, 840), -- Gimnasio Principal, 14:00
          -- Bono 40: Piscina - 10 usos (compra #23), 2/10 usos
          (40, 1, 57, 540), -- Piscina Interior, 09:00
          (40, 1, 36, 1020), -- Piscina Interior, 17:00
          -- Bono 41: Gimnasio - 10 usos (compra #24), 1/10 usos
          (41, 4, 13, 900), -- Gimnasio Principal, 15:00
          -- Bono 42: Piscina - 15 usos (compra #25), 1/15 usos
          (42, 2, 26, 480), -- Piscina Exterior, 08:00
          -- Bono 43: Gimnasio - 15 usos (compra #25), 2/15 usos
          (43, 4, 13, 510), -- Gimnasio Principal, 08:30
          (43, 4, 4, 810), -- Gimnasio Principal, 13:30
          -- Bono 44: Piscina - 5 usos (compra #26), 1/5 usos
          (44, 2, 8, 750), -- Piscina Exterior, 12:30
          -- Bono 45: Tenis - 5 usos (compra #27), 2/5 usos
          (45, 5, 18, 720), -- Pista de Tenis 1, 12:00
          (45, 6, 4, 720) -- Pista de Tenis 2, 12:00
     ) AS t(v, f, d, m);

COMMIT;

-- =========================================================
-- 15. RESERVAS Y SOCIOS PARTICIPANTES
--
-- Reservas repartidas a lo largo del año 2026.
-- Garantiza la consistencia referencial con facility (1..6) y club_member (1..10).
-- =========================================================

INSERT INTO reservation (facility_id, start_datetime, duration_hours) VALUES
                                                                          (5, '2026-01-15 10:00:00', 1),
                                                                          (4, '2026-02-10 17:00:00', 2),
                                                                          (1, '2026-03-05 11:00:00', 1),
                                                                          (6, '2026-04-12 16:00:00', 1),
                                                                          (2, '2026-05-20 12:00:00', 2),
                                                                          (5, '2026-06-18 18:00:00', 1),
                                                                          (4, '2026-07-22 09:00:00', 1),
                                                                          (6, '2026-08-14 17:00:00', 2),
                                                                          (1, '2026-09-08 10:00:00', 1),
                                                                          (5, '2026-10-03 15:00:00', 1),
                                                                          (2, '2026-11-11 11:00:00', 2),
                                                                          (4, '2026-12-01 18:00:00', 1);

INSERT INTO reservation_member (reservation_id, member_id) VALUES
                                                               (1, 1),
                                                               (1, 2),
                                                               (2, 3),
                                                               (3, 4),
                                                               (4, 5),
                                                               (4, 6),
                                                               (5, 7),
                                                               (6, 8),
                                                               (7, 9),
                                                               (8, 10),
                                                               (8, 1),
                                                               (9, 2),
                                                               (10, 3),
                                                               (11, 4),
                                                               (12, 5);

COMMIT;

-- =========================================================
-- 16. RESERVAS DE PRUEBA - HU 36870
-- Fechas relativas a CURRENT_DATE para poder probar cancelaciones.
-- Los escenarios se identifican por el NIF del socio organizador.
-- =========================================================

INSERT INTO club_member (name, birth_date, large_family, iban, nif) VALUES
    ('Cancelación - Individual', '1995-01-15', FALSE, 'ES4000000000013687000001', 'HU36870-IND'),
    ('Cancelación - Forzosa', '1995-01-15', FALSE, 'ES9100000000063687000002', 'HU36870-FORCED'),
    ('Cancelación - Grupo 3 A', '1995-01-15', FALSE, 'ES4800000000003687000003', 'HU36870-G3A'),
    ('Cancelación - Grupo 3 B', '1995-01-15', FALSE, 'ES0200000000053687000004', 'HU36870-G3B'),
    ('Cancelación - Grupo 3 C', '1995-01-15', FALSE, 'ES9100000000003687000005', 'HU36870-G3C'),
    ('Cancelación - Grupo 2 A', '1995-01-15', FALSE, 'ES1000000000043687000006', 'HU36870-G2A'),
    ('Cancelación - Grupo 2 B', '1995-01-15', FALSE, 'ES6100000000093687000007', 'HU36870-G2B'),
    ('Cancelación - Bloqueado', '1995-01-15', FALSE, 'ES1800000000033687000008', 'HU36870-BLOCK'),
    ('Cancelación - Otra individual', '1995-01-15', FALSE, 'ES6900000000083687000009', 'HU36870-IND2');

UPDATE club_member SET data_terms_accepted = TRUE WHERE nif LIKE 'HU36870-%';

INSERT INTO voucher_purchase
(member_id, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
SELECT m.id, vt.price, 0.00, 0.00, vt.price
FROM club_member m
         JOIN voucher_type vt ON vt.included_uses = 5
    AND vt.facility_type = CASE
                               WHEN m.nif IN ('HU36870-G3A', 'HU36870-G3B', 'HU36870-G3C',
                                              'HU36870-G2A', 'HU36870-G2B') THEN 'PADEL'
                               WHEN m.nif = 'HU36870-FORCED' THEN 'GYM'
                               ELSE 'POOL'
        END
WHERE m.nif LIKE 'HU36870-%';

INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price
FROM voucher_purchase vp
         JOIN club_member m ON m.id = vp.member_id
         JOIN voucher_type vt ON vt.included_uses = 5
    AND vt.facility_type = CASE
                               WHEN m.nif IN ('HU36870-G3A', 'HU36870-G3B', 'HU36870-G3C',
                                              'HU36870-G2A', 'HU36870-G2B') THEN 'PADEL'
                               WHEN m.nif = 'HU36870-FORCED' THEN 'GYM'
                               ELSE 'POOL'
        END
WHERE m.nif LIKE 'HU36870-%';

-- Reservas futuras: la primera fecha es el siguiente lunes, nunca hoy.
INSERT INTO reservation
(facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT f.id,
       DATEADD('HOUR', scenarios.start_hour,
               DATEADD('DAY', 8 - EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE)
                   + scenarios.day_offset,
                       CAST(CURRENT_DATE AS TIMESTAMP))),
       1, organizer.id
FROM (VALUES
          ('HU36870-IND', 'Piscina Interior', 0, 9),
          ('HU36870-FORCED', 'Gimnasio Principal', 0, 10),
          ('HU36870-G3A', 'Pista de Padel 1', 1, 10),
          ('HU36870-G2A', 'Pista de Padel 1', 2, 10),
          ('HU36870-BLOCK', 'Piscina Exterior', 4, 12),
          ('HU36870-IND2', 'Piscina Interior', 0, 13),
          ('RESERVA0001', 'Campo de Futbol 7', 3, 10)
     ) AS scenarios(organizer_nif, facility_name, day_offset, start_hour)
         JOIN club_member organizer ON organizer.nif = scenarios.organizer_nif
         JOIN facility f ON f.name = scenarios.facility_name;

-- Participantes de las reservas futuras de prueba.
INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, participant.id
FROM (VALUES
          ('HU36870-IND', 'HU36870-IND'),
          ('HU36870-FORCED', 'HU36870-FORCED'),
          ('HU36870-G3A', 'HU36870-G3A'),
          ('HU36870-G3A', 'HU36870-G3B'),
          ('HU36870-G3A', 'HU36870-G3C'),
          ('HU36870-G2A', 'HU36870-G2A'),
          ('HU36870-G2A', 'HU36870-G2B'),
          ('HU36870-BLOCK', 'HU36870-BLOCK'),
          ('HU36870-IND2', 'HU36870-IND2')
     ) AS participants(organizer_nif, participant_nif)
         JOIN club_member organizer ON organizer.nif = participants.organizer_nif
         JOIN reservation r ON r.organizer_member_id = organizer.id
    AND r.start_datetime > CURRENT_TIMESTAMP
         JOIN club_member participant ON participant.nif = participants.participant_nif;

-- Reserva de fútbol con 15 participantes (mínimo 14).
INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, participant.id
FROM reservation r
         JOIN club_member organizer ON organizer.id = r.organizer_member_id
         JOIN club_member participant
              ON participant.nif BETWEEN 'RESERVA0001' AND 'RESERVA0015'
WHERE organizer.nif = 'RESERVA0001'
  AND r.start_datetime > CURRENT_TIMESTAMP;

-- Un uso de bono, por socio y reserva, para poder devolver el uso correcto.
INSERT INTO voucher_use
(voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, participant.id, CURRENT_TIMESTAMP
FROM reservation_member rm
         JOIN reservation r ON r.id = rm.reservation_id
         JOIN club_member participant ON participant.id = rm.member_id
         JOIN voucher_purchase vp ON vp.member_id = participant.id
         JOIN voucher v ON v.purchase_id = vp.id
         JOIN voucher_type vt ON vt.id = v.voucher_type_id
         JOIN facility f ON f.id = r.facility_id AND f.type = vt.facility_type
WHERE participant.nif LIKE 'HU36870-%'
  AND r.start_datetime > CURRENT_TIMESTAMP;

INSERT INTO voucher_use
(voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, participant.id, CURRENT_TIMESTAMP
FROM reservation_member rm
         JOIN reservation r ON r.id = rm.reservation_id
         JOIN club_member organizer ON organizer.id = r.organizer_member_id
         JOIN club_member participant ON participant.id = rm.member_id
         JOIN voucher_purchase vp ON vp.member_id = participant.id
         JOIN voucher v ON v.purchase_id = vp.id
         JOIN voucher_type vt ON vt.id = v.voucher_type_id
         JOIN facility f ON f.id = r.facility_id AND f.type = vt.facility_type
WHERE organizer.nif = 'RESERVA0001'
  AND participant.nif BETWEEN 'RESERVA0001' AND 'RESERVA0015'
  AND r.start_datetime > CURRENT_TIMESTAMP;

-- Padel con dos participantes: una solicitud pendiente.
INSERT INTO reservation_cancellation
(reservation_id, member_id, reason, status, requested_at)
SELECT r.id, participant.id, 'VOLUNTARY', 'REQUESTED', CURRENT_TIMESTAMP
FROM reservation r
         JOIN club_member organizer ON organizer.id = r.organizer_member_id
         JOIN club_member participant ON participant.nif = 'HU36870-G2A'
WHERE organizer.nif = 'HU36870-G2A'
  AND r.start_datetime > CURRENT_TIMESTAMP;

-- Tres cancelaciones ya completadas para probar el bloqueo semanal.
-- Se realizaron en el último día de apertura anterior a hoy.
INSERT INTO reservation
(facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT f.id,
       DATEADD('HOUR', history.start_hour,
               DATEADD('DAY',
                       CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 1
                                THEN -2 ELSE -1 END,
                       CAST(CURRENT_DATE AS TIMESTAMP))),
       1, organizer.id
FROM (VALUES (11), (13), (15)) AS history(start_hour)
         JOIN club_member organizer ON organizer.nif = 'HU36870-BLOCK'
         JOIN facility f ON f.name = 'Piscina Exterior';

-- Los usos de estas reservas quedaron consumidos (cancelación a menos de 12 h).
INSERT INTO voucher_use
(voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, member.id,
       DATEADD('HOUR', -6, r.start_datetime)
FROM reservation r
         JOIN club_member member ON member.id = r.organizer_member_id
         JOIN voucher_purchase vp ON vp.member_id = member.id
         JOIN voucher v ON v.purchase_id = vp.id
         JOIN voucher_type vt ON vt.id = v.voucher_type_id
         JOIN facility f ON f.id = r.facility_id AND f.type = vt.facility_type
WHERE member.nif = 'HU36870-BLOCK'
  AND r.start_datetime < CURRENT_TIMESTAMP;

INSERT INTO reservation_cancellation
(reservation_id, member_id, reason, status, requested_at, resolved_at)
SELECT r.id, member.id, 'VOLUNTARY', 'COMPLETED',
       DATEADD('HOUR', -4, r.start_datetime),
       DATEADD('HOUR', -3, r.start_datetime)
FROM reservation r
         JOIN club_member member ON member.id = r.organizer_member_id
WHERE member.nif = 'HU36870-BLOCK'
  AND r.start_datetime < CURRENT_TIMESTAMP;

COMMIT;

-- =========================================================
-- 17. ÓRDENES DE REPARACIÓN - HU 36874
-- =========================================================

-- Pista de Tenis 2: incidencia asignada a Hugo.
INSERT INTO incident (facility_id, creator_id, assignee_id, type, status, description, created_at)
VALUES (6, 8, 9, 'FACILITIES', 'ASSIGNED', 'El anclaje de la red de tenis está suelto.',
        DATEADD('DAY', -1, CURRENT_TIMESTAMP));

INSERT INTO incident_history (incident_id, author_id, change_type, previous_value, new_value, created_at)
SELECT i.id, NULL, 'ASSIGNMENT', NULL, CAST(i.assignee_id AS VARCHAR), i.created_at
FROM incident i WHERE i.id = 5;

INSERT INTO incident_history (incident_id, author_id, change_type, previous_value, new_value, created_at)
SELECT i.id, NULL, 'STATUS', 'OPEN', i.status, i.created_at
FROM incident i WHERE i.id = 5;

INSERT INTO repair_order (incident_id, created_by_employee_id, created_at, starts_at, estimated_end_at, estimated_person_hours)
SELECT id, assignee_id, DATEADD('HOUR', -3, CURRENT_TIMESTAMP),
       DATEADD('HOUR', 8, DATEADD('DAY', 8 - EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE), CAST(CURRENT_DATE AS TIMESTAMP))),
       DATEADD('MINUTE', 855, DATEADD('DAY', 8 - EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE), CAST(CURRENT_DATE AS TIMESTAMP))),
       4.00
FROM incident WHERE id = 5;

INSERT INTO repair_order_extension (repair_order_id, created_by_employee_id, created_at, additional_person_hours)
SELECT ro.id, ro.created_by_employee_id, DATEADD('HOUR', e.hours_after_creation, ro.created_at), e.extra_hours
FROM repair_order ro
CROSS JOIN (VALUES (1, 1.50), (2, 0.75)) AS e(hours_after_creation, extra_hours)
WHERE ro.incident_id = 5;

-- Piscina Interior: la reparación terminó ayer antes de la apertura.
INSERT INTO repair_order (incident_id, created_by_employee_id, created_at, starts_at, estimated_end_at, estimated_person_hours, completed_at)
SELECT id, assignee_id, DATEADD('HOUR', -18, CAST(CURRENT_DATE AS TIMESTAMP)),
       DATEADD('HOUR', -18, CAST(CURRENT_DATE AS TIMESTAMP)),
       DATEADD('HOUR', 14, CAST(CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM DATEADD('DAY', -1, CURRENT_DATE)) = 7
           THEN CURRENT_DATE ELSE DATEADD('DAY', -1, CURRENT_DATE) END AS TIMESTAMP)), 6.00,
       DATEADD('HOUR', -17, CAST(CURRENT_DATE AS TIMESTAMP))
FROM incident WHERE id = 1;

-- =========================================================
-- 18. TERCEROS PARA ALQUILER DE INSTALACIONES
-- =========================================================

INSERT INTO external_customer (legal_name, tax_id, contact_email, contact_phone) VALUES
    ('Empresa de eventos Alfa', 'B12345678', 'contacto@alfa.es', '600111222'),
    ('Club Deportivo Beta', 'B87654321', 'info@beta.es', '600333444'),
    ('Asociación Gamma', 'G12345678', 'gamma@example.com', '600555666');

COMMIT;

-- Escenarios adicionales de cancelación HU 36870.
INSERT INTO facility (name, type, team_id, capacity) VALUES
    ('HU70 Piscina general', 'POOL', 1, 30),
    ('HU70 Piscina 12 horas', 'POOL', 1, 30),
    ('HU70 Piscina 1 hora', 'POOL', 1, 30),
    ('HU70 Piscina en curso', 'POOL', 1, 30),
    ('HU70 Padel grupos', 'PADEL', 2, 4),
    ('HU70 Padel plazos', 'PADEL', 2, 4),
    ('HU70 Padel caduca', 'PADEL', 2, 4),
    ('HU70 Padel pendiente forzosa', 'PADEL', 2, 4),
    ('HU70 Futbol 16', 'FOOTBALL', 2, 32),
    ('HU70 Gimnasio reparacion', 'GYM', 2, 30),
    ('HU70 Gimnasio cursillo', 'GYM', 2, 30),
    ('HU70 Gimnasio terceros', 'GYM', 2, 30);

CREATE LOCAL TEMPORARY TABLE hu70_members (nif VARCHAR(20), name VARCHAR(100), facility_type VARCHAR(50));
INSERT INTO hu70_members VALUES
    ('HU70-LARGO', 'HU70 Individual mas 12 horas', 'POOL'),
    ('HU70-MEDIO', 'HU70 Individual entre 1 y 12 horas', 'POOL'),
    ('HU70-BREVE', 'HU70 Individual menos de 1 hora', 'POOL'),
    ('HU70-CURSO', 'HU70 Individual ya comenzada', 'POOL'),
    ('HU70-DOS', 'HU70 Dos cancelaciones', 'POOL'),
    ('HU70-VENCIDO', 'HU70 Bloqueo finalizado', 'POOL'),
    ('HU70-REPARA', 'HU70 Forzosa reparacion', 'GYM'),
    ('HU70-CURSILLO', 'HU70 Forzosa cursillo', 'GYM'),
    ('HU70-TERCERO', 'HU70 Forzosa terceros', 'GYM'),
    ('HU70-SOLA', 'HU70 Grupo solicitud A', 'PADEL'),
    ('HU70-SOLB', 'HU70 Grupo solicitud B', 'PADEL'),
    ('HU70-TODA', 'HU70 Grupo completo A', 'PADEL'),
    ('HU70-TODB', 'HU70 Grupo completo B', 'PADEL'),
    ('HU70-DIFA', 'HU70 Grupo plazos A', 'PADEL'),
    ('HU70-DIFB', 'HU70 Grupo plazos B', 'PADEL'),
    ('HU70-EXPA', 'HU70 Grupo caduca A', 'PADEL'),
    ('HU70-EXPB', 'HU70 Grupo caduca B', 'PADEL'),
    ('HU70-MIX', 'HU70 Dos solicitudes pendientes', 'PADEL'),
    ('HU70-MIX1', 'HU70 Acompanante pendiente 1', 'PADEL'),
    ('HU70-MIX2', 'HU70 Acompanante pendiente 2', 'PADEL'),
    ('HU70-MIX3', 'HU70 Acompanante pendiente 3', 'PADEL'),
    ('HU70-BLOQA', 'HU70 Bloqueado pendiente A', 'PADEL'),
    ('HU70-BLOQB', 'HU70 Bloqueado pendiente B', 'PADEL'),
    ('HU70-FORZA', 'HU70 Forzosa grupo A', 'PADEL'),
    ('HU70-FORZB', 'HU70 Forzosa grupo B', 'PADEL'),
    ('HU70-F01', 'HU70 Futbol 01', 'FOOTBALL'),
    ('HU70-F02', 'HU70 Futbol 02', 'FOOTBALL'),
    ('HU70-F03', 'HU70 Futbol 03', 'FOOTBALL'),
    ('HU70-F04', 'HU70 Futbol 04', 'FOOTBALL'),
    ('HU70-F05', 'HU70 Futbol 05', 'FOOTBALL'),
    ('HU70-F06', 'HU70 Futbol 06', 'FOOTBALL'),
    ('HU70-F07', 'HU70 Futbol 07', 'FOOTBALL'),
    ('HU70-F08', 'HU70 Futbol 08', 'FOOTBALL'),
    ('HU70-F09', 'HU70 Futbol 09', 'FOOTBALL'),
    ('HU70-F10', 'HU70 Futbol 10', 'FOOTBALL'),
    ('HU70-F11', 'HU70 Futbol 11', 'FOOTBALL'),
    ('HU70-F12', 'HU70 Futbol 12', 'FOOTBALL'),
    ('HU70-F13', 'HU70 Futbol 13', 'FOOTBALL'),
    ('HU70-F14', 'HU70 Futbol 14', 'FOOTBALL'),
    ('HU70-F15', 'HU70 Futbol 15', 'FOOTBALL'),
    ('HU70-F16', 'HU70 Futbol 16', 'FOOTBALL');

INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted, created_at)
SELECT name, DATE '1995-01-15', FALSE, 'ES9121000418450200051332', nif, TRUE,
       DATEADD('DAY', -45, CURRENT_TIMESTAMP) FROM hu70_members;

INSERT INTO voucher_purchase (member_id, purchased_at, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
SELECT m.id, DATEADD('DAY', -30, CURRENT_TIMESTAMP), vt.price, 0, 0, vt.price
FROM hu70_members hm JOIN club_member m ON m.nif = hm.nif
JOIN voucher_type vt ON vt.facility_type = hm.facility_type AND vt.included_uses = 5;

INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price FROM hu70_members hm
JOIN club_member m ON m.nif = hm.nif JOIN voucher_purchase vp ON vp.member_id = m.id
JOIN voucher_type vt ON vt.facility_type = hm.facility_type AND vt.included_uses = 5;

INSERT INTO voucher_purchase (member_id, purchased_at, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
SELECT m.id, DATEADD('DAY', -30, CURRENT_TIMESTAMP), vt.price, 0, 0, vt.price
FROM club_member m JOIN voucher_type vt ON vt.facility_type = 'POOL' AND vt.included_uses = 5
WHERE m.nif = 'HU70-BLOQA';

INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price FROM voucher_purchase vp
JOIN club_member m ON m.id = vp.member_id AND m.nif = 'HU70-BLOQA'
JOIN voucher_type vt ON vt.facility_type = 'POOL' AND vt.included_uses = 5
WHERE NOT EXISTS (SELECT 1 FROM voucher v WHERE v.purchase_id = vp.id);

CREATE LOCAL TEMPORARY TABLE hu70_clock AS
SELECT
    DATEADD('DAY', 15 - EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE), CAST(CURRENT_DATE AS TIMESTAMP)) AS base_monday,
    CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) < 7 AND CAST(LOCALTIMESTAMP AS TIME) < TIME '18:00'
         THEN CASE WHEN CAST(LOCALTIMESTAMP AS TIME) < TIME '06:00'
                   THEN DATEADD('HOUR', 8, CAST(CURRENT_DATE AS TIMESTAMP))
                   ELSE DATEADD('HOUR', 2, DATE_TRUNC('HOUR', LOCALTIMESTAMP)) END
         ELSE DATEADD('HOUR', 8, DATEADD('DAY', CASE EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE)
                    WHEN 6 THEN 2 ELSE 1 END, CAST(CURRENT_DATE AS TIMESTAMP))) END AS middle_start,
    CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) < 7
                   AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '08:00'
                   AND CAST(LOCALTIMESTAMP AS TIME) < TIME '19:00'
         THEN DATEADD('HOUR', 1, DATE_TRUNC('HOUR', LOCALTIMESTAMP))
         ELSE DATEADD('HOUR', 8, DATEADD('DAY', CASE
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 6
                         AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '19:00' THEN 2
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 7 THEN 1
                    WHEN CAST(LOCALTIMESTAMP AS TIME) < TIME '08:00' THEN 0
                    ELSE 1 END, CAST(CURRENT_DATE AS TIMESTAMP))) END AS soon_start,
    CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) < 7
                   AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '08:00'
                   AND CAST(LOCALTIMESTAMP AS TIME) < TIME '20:00'
         THEN DATE_TRUNC('HOUR', LOCALTIMESTAMP)
         ELSE DATEADD('HOUR', 19, DATEADD('DAY', CASE
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 1
                         AND CAST(LOCALTIMESTAMP AS TIME) < TIME '08:00' THEN -2
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 7 THEN -1
                    WHEN CAST(LOCALTIMESTAMP AS TIME) >= TIME '20:00' THEN 0
                    ELSE -1 END, CAST(CURRENT_DATE AS TIMESTAMP))) END AS running_start;

CREATE LOCAL TEMPORARY TABLE hu70_cases (case_id VARCHAR(20), owner_nif VARCHAR(20), facility_name VARCHAR(100), start_at TIMESTAMP);
INSERT INTO hu70_cases
SELECT t.case_id, t.owner_nif, t.facility_name,
       DATEADD('HOUR', t.start_hour, DATEADD('DAY', t.day_offset, c.base_monday))
FROM hu70_clock c CROSS JOIN (VALUES
    ('LONG', 'HU70-LARGO', 'HU70 Piscina general', 0, 8),
    ('TWO', 'HU70-DOS', 'HU70 Piscina general', 0, 10),
    ('EXPIRED', 'HU70-VENCIDO', 'HU70 Piscina general', 0, 12),
    ('REQ', 'HU70-SOLA', 'HU70 Padel grupos', 0, 8),
    ('ALL', 'HU70-TODA', 'HU70 Padel grupos', 0, 10),
    ('MIX1', 'HU70-MIX', 'HU70 Padel grupos', 0, 12),
    ('BLOCKGROUP', 'HU70-BLOQA', 'HU70 Padel grupos', 0, 14),
    ('MIX2', 'HU70-MIX', 'HU70 Padel grupos', 2, 10),
    ('MIX3', 'HU70-MIX', 'HU70 Padel grupos', 4, 10),
    ('REPAIR', 'HU70-REPARA', 'HU70 Gimnasio reparacion', 2, 10),
    ('COURSE', 'HU70-CURSILLO', 'HU70 Gimnasio cursillo', 1, 10),
    ('RENT', 'HU70-TERCERO', 'HU70 Gimnasio terceros', 3, 10),
    ('FOOT', 'HU70-F01', 'HU70 Futbol 16', 3, 10),
    ('FORCEGROUP', 'HU70-FORZA', 'HU70 Padel pendiente forzosa', 3, 10)
) t(case_id, owner_nif, facility_name, day_offset, start_hour);
INSERT INTO hu70_cases SELECT 'MID', 'HU70-MEDIO', 'HU70 Piscina 12 horas', middle_start FROM hu70_clock;
INSERT INTO hu70_cases SELECT 'SOON', 'HU70-BREVE', 'HU70 Piscina 1 hora', soon_start FROM hu70_clock;
INSERT INTO hu70_cases SELECT 'RUN', 'HU70-CURSO', 'HU70 Piscina en curso', running_start FROM hu70_clock;
INSERT INTO hu70_cases SELECT 'DIFF', 'HU70-DIFA', 'HU70 Padel plazos', middle_start FROM hu70_clock;
INSERT INTO hu70_cases SELECT 'EXP', 'HU70-EXPA', 'HU70 Padel caduca', soon_start FROM hu70_clock;

INSERT INTO reservation (facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT f.id, c.start_at, 1, m.id FROM hu70_cases c
JOIN club_member m ON m.nif = c.owner_nif JOIN facility f ON f.name = c.facility_name;

INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, m.id FROM hu70_cases c JOIN club_member m ON m.nif = c.owner_nif
JOIN facility f ON f.name = c.facility_name
JOIN reservation r ON r.organizer_member_id = m.id AND r.facility_id = f.id AND r.start_datetime = c.start_at;

INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, m.id FROM (VALUES
    ('REQ', 'HU70-SOLB'), ('ALL', 'HU70-TODB'), ('DIFF', 'HU70-DIFB'),
    ('EXP', 'HU70-EXPB'), ('MIX1', 'HU70-MIX1'), ('MIX2', 'HU70-MIX2'),
    ('MIX3', 'HU70-MIX3'), ('BLOCKGROUP', 'HU70-BLOQB'), ('FORCEGROUP', 'HU70-FORZB'),
    ('FOOT', 'HU70-F02'), ('FOOT', 'HU70-F03'), ('FOOT', 'HU70-F04'),
    ('FOOT', 'HU70-F05'), ('FOOT', 'HU70-F06'), ('FOOT', 'HU70-F07'),
    ('FOOT', 'HU70-F08'), ('FOOT', 'HU70-F09'), ('FOOT', 'HU70-F10'),
    ('FOOT', 'HU70-F11'), ('FOOT', 'HU70-F12'), ('FOOT', 'HU70-F13'),
    ('FOOT', 'HU70-F14'), ('FOOT', 'HU70-F15'), ('FOOT', 'HU70-F16')
) p(case_id, member_nif)
JOIN hu70_cases c ON c.case_id = p.case_id JOIN club_member owner ON owner.nif = c.owner_nif
JOIN facility f ON f.name = c.facility_name
JOIN reservation r ON r.organizer_member_id = owner.id AND r.facility_id = f.id AND r.start_datetime = c.start_at
JOIN club_member m ON m.nif = p.member_nif;

INSERT INTO voucher_use (voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, m.id,
       LEAST(DATEADD('DAY', -7, CURRENT_TIMESTAMP), DATEADD('HOUR', -1, r.start_datetime))
FROM hu70_cases c JOIN club_member owner ON owner.nif = c.owner_nif
JOIN facility f ON f.name = c.facility_name
JOIN reservation r ON r.organizer_member_id = owner.id AND r.facility_id = f.id AND r.start_datetime = c.start_at
JOIN reservation_member rm ON rm.reservation_id = r.id JOIN club_member m ON m.id = rm.member_id
JOIN voucher_purchase vp ON vp.member_id = m.id JOIN voucher v ON v.purchase_id = vp.id
JOIN voucher_type vt ON vt.id = v.voucher_type_id AND vt.facility_type = f.type;

INSERT INTO reservation_cancellation (reservation_id, member_id, reason, status, requested_at)
SELECT r.id, owner.id, 'VOLUNTARY', 'REQUESTED',
       CASE c.case_id
           WHEN 'DIFF' THEN LEAST(DATEADD('HOUR', -13, c.start_at), DATEADD('SECOND', -1, CURRENT_TIMESTAMP))
           WHEN 'EXP' THEN LEAST(DATEADD('HOUR', -2, c.start_at), DATEADD('SECOND', -1, CURRENT_TIMESTAMP))
           WHEN 'BLOCKGROUP' THEN DATEADD('DAY', -4, CURRENT_TIMESTAMP)
           WHEN 'MIX1' THEN DATEADD('DAY', -2, CURRENT_TIMESTAMP)
           WHEN 'MIX2' THEN DATEADD('DAY', -1, CURRENT_TIMESTAMP)
           ELSE DATEADD('MINUTE', -10, CURRENT_TIMESTAMP) END
FROM hu70_cases c JOIN club_member owner ON owner.nif = c.owner_nif
JOIN facility f ON f.name = c.facility_name
JOIN reservation r ON r.organizer_member_id = owner.id AND r.facility_id = f.id AND r.start_datetime = c.start_at
WHERE c.case_id IN ('ALL', 'DIFF', 'EXP', 'MIX1', 'MIX2', 'BLOCKGROUP', 'FORCEGROUP');

CREATE LOCAL TEMPORARY TABLE hu70_history (nif VARCHAR(20), days_ago INT, start_hour INT);
INSERT INTO hu70_history VALUES
    ('HU70-DOS', 3, 10), ('HU70-DOS', 2, 12),
    ('HU70-VENCIDO', 14, 10), ('HU70-VENCIDO', 13, 12), ('HU70-VENCIDO', 12, 14),
    ('HU70-BLOQA', 3, 14), ('HU70-BLOQA', 2, 16);

INSERT INTO reservation (facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT f.id, DATEADD('HOUR', h.start_hour, DATEADD('DAY',
       -h.days_ago - CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM DATEADD('DAY', -h.days_ago, CURRENT_DATE)) = 7
                          THEN 1 ELSE 0 END, CAST(CURRENT_DATE AS TIMESTAMP))), 1, m.id
FROM hu70_history h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = 'HU70 Piscina general';

INSERT INTO voucher_use (voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, m.id, DATEADD('HOUR', -6, r.start_datetime)
FROM hu70_history h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = 'HU70 Piscina general'
JOIN reservation r ON r.organizer_member_id = m.id AND r.facility_id = f.id AND r.start_datetime =
    DATEADD('HOUR', h.start_hour, DATEADD('DAY', -h.days_ago - CASE
        WHEN EXTRACT(ISO_DAY_OF_WEEK FROM DATEADD('DAY', -h.days_ago, CURRENT_DATE)) = 7 THEN 1 ELSE 0 END,
        CAST(CURRENT_DATE AS TIMESTAMP)))
JOIN voucher_purchase vp ON vp.member_id = m.id JOIN voucher v ON v.purchase_id = vp.id
JOIN voucher_type vt ON vt.id = v.voucher_type_id AND vt.facility_type = 'POOL';

INSERT INTO reservation_cancellation (reservation_id, member_id, reason, status, requested_at, resolved_at)
SELECT r.id, m.id, 'VOLUNTARY', 'COMPLETED', DATEADD('HOUR', -4, r.start_datetime), DATEADD('HOUR', -3, r.start_datetime)
FROM hu70_history h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = 'HU70 Piscina general'
JOIN reservation r ON r.organizer_member_id = m.id AND r.facility_id = f.id AND r.start_datetime =
    DATEADD('HOUR', h.start_hour, DATEADD('DAY', -h.days_ago - CASE
        WHEN EXTRACT(ISO_DAY_OF_WEEK FROM DATEADD('DAY', -h.days_ago, CURRENT_DATE)) = 7 THEN 1 ELSE 0 END,
        CAST(CURRENT_DATE AS TIMESTAMP)));

INSERT INTO incident (facility_id, creator_id, assignee_id, type, status, description, created_at)
SELECT f.id, e.id, e.id, 'FACILITIES', 'ASSIGNED', 'HU70 incidencia para cancelacion forzosa', CURRENT_TIMESTAMP
FROM facility f JOIN employee e ON e.name = 'Ana' AND e.role = 'EMPLOYEE'
WHERE f.name IN ('HU70 Gimnasio reparacion', 'HU70 Padel pendiente forzosa');

INSERT INTO employee (name, role, is_active, vacation_days, personal_leave_days, team_id)
VALUES ('Entrenadora HU70', 'TRAINER', TRUE, 22, 11, NULL);

INSERT INTO schedule (employee_id, start_date, end_date, shift_type, monday_start, tuesday_start,
                      wednesday_start, thursday_start, friday_start, saturday_start, sunday_start)
SELECT id, CURRENT_DATE, DATEADD('DAY', 90, CURRENT_DATE), 'FULL_TIME',
       TIME '08:00', TIME '08:00', TIME '08:00', TIME '08:00', TIME '08:00', NULL, NULL
FROM employee WHERE name = 'Entrenadora HU70' AND role = 'TRAINER';

DROP TABLE hu70_history;
DROP TABLE hu70_cases;
DROP TABLE hu70_clock;
DROP TABLE hu70_members;
COMMIT;

-- Escenarios de demostración HU 36874.
INSERT INTO facility (name, type, team_id, capacity) VALUES
    ('HU74 Emision', 'GYM', 1, 30),
    ('HU74 Ampliacion', 'GYM', 1, 30),
    ('HU74 Alquiler', 'GYM', 1, 30),
    ('HU74 Intervalos', 'GYM', 1, 30),
    ('HU74 Cierre anticipado', 'GYM', 1, 30),
    ('HU74 Reasignacion', 'GYM', 1, 30),
    ('HU74 Pendiente respuesta', 'GYM', 1, 30),
    ('HU74 Sin asignar', 'GYM', 1, 30),
    ('HU74 Incidencia cerrada', 'GYM', 1, 30),
    ('HU74 Orden cerrada', 'GYM', 1, 30),
    ('HU74 Cierre automatico', 'GYM', 1, 30),
    ('HU74 Horario apertura', 'GYM', 1, 30),
    ('HU74 Actividad en curso', 'GYM', 1, 30);

CREATE LOCAL TEMPORARY TABLE hu74_members (nif VARCHAR(20), name VARCHAR(100));
INSERT INTO hu74_members VALUES
    ('HU74-EMISION', 'HU74 Socio emision'),
    ('HU74-AMPLIA', 'HU74 Socio ampliacion'),
    ('HU74-CIERRE', 'HU74 Socio cierre anticipado'),
    ('HU74-HUECO', 'HU74 Socio intervalos libres'),
    ('HU74-CURSO', 'HU74 Socio actividad en curso');

INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted, created_at)
SELECT name, DATE '1995-01-15', FALSE, 'ES9121000418450200051332', nif, TRUE,
       DATEADD('DAY', -45, CURRENT_TIMESTAMP) FROM hu74_members;

INSERT INTO voucher_purchase (member_id, purchased_at, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
SELECT m.id, DATEADD('DAY', -30, CURRENT_TIMESTAMP), vt.price, 0, 0, vt.price
FROM hu74_members hm JOIN club_member m ON m.nif = hm.nif
JOIN voucher_type vt ON vt.facility_type = 'GYM' AND vt.included_uses = 5;

INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price FROM hu74_members hm JOIN club_member m ON m.nif = hm.nif
JOIN voucher_purchase vp ON vp.member_id = m.id
JOIN voucher_type vt ON vt.facility_type = 'GYM' AND vt.included_uses = 5;

CREATE LOCAL TEMPORARY TABLE hu74_clock AS
SELECT DATEADD('DAY', 15 - EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE), CAST(CURRENT_DATE AS TIMESTAMP)) AS monday,
    DATEADD('DAY', CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 1 THEN -2 ELSE -1 END,
            CAST(CURRENT_DATE AS TIMESTAMP)) AS last_open_day,
    CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) < 7
                   AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '08:00'
                   AND CAST(LOCALTIMESTAMP AS TIME) < TIME '19:56'
         THEN DATEADD('MINUTE', 1, LOCALTIMESTAMP)
         ELSE DATEADD('HOUR', 8, DATEADD('DAY', CASE
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 6
                         AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '19:56' THEN 2
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 7 THEN 1
                    WHEN CAST(LOCALTIMESTAMP AS TIME) < TIME '08:00' THEN 0
                    ELSE 1 END, CAST(CURRENT_DATE AS TIMESTAMP))) END AS automatic_start,
    CASE WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) < 7
                   AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '08:00'
                   AND CAST(LOCALTIMESTAMP AS TIME) < TIME '19:55'
         THEN DATE_TRUNC('HOUR', LOCALTIMESTAMP)
         ELSE DATEADD('HOUR', 8, DATEADD('DAY', CASE
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 6
                         AND CAST(LOCALTIMESTAMP AS TIME) >= TIME '19:55' THEN 2
                    WHEN EXTRACT(ISO_DAY_OF_WEEK FROM CURRENT_DATE) = 7 THEN 1
                    WHEN CAST(LOCALTIMESTAMP AS TIME) < TIME '08:00' THEN 0
                    ELSE 1 END, CAST(CURRENT_DATE AS TIMESTAMP))) END AS ongoing_start;

CREATE LOCAL TEMPORARY TABLE hu74_incidents (facility_name VARCHAR(100), description VARCHAR(100), status VARCHAR(30), assignee VARCHAR(30));
INSERT INTO hu74_incidents VALUES
    ('HU74 Emision', 'HU74 emitir: reserva y cursillo', 'ASSIGNED', 'Ana'),
    ('HU74 Ampliacion', 'HU74 ampliar: reserva cursillo y alquiler', 'ASSIGNED', 'Ana'),
    ('HU74 Alquiler', 'HU74 emitir: alquiler a terceros', 'ASSIGNED', 'Ana'),
    ('HU74 Intervalos', 'HU74 intervalos: primera incidencia', 'ASSIGNED', 'Ana'),
    ('HU74 Intervalos', 'HU74 intervalos: segunda incidencia', 'ASSIGNED', 'Ana'),
    ('HU74 Cierre anticipado', 'HU74 cerrar sin recuperar cancelaciones', 'ASSIGNED', 'Ana'),
    ('HU74 Reasignacion', 'HU74 reasignar orden abierta a Bruno', 'ASSIGNED', 'Ana'),
    ('HU74 Pendiente respuesta', 'HU74 emitir pendiente de respuesta', 'PENDING_REPLY', 'Ana'),
    ('HU74 Sin asignar', 'HU74 incidencia abierta sin responsable', 'OPEN', NULL),
    ('HU74 Incidencia cerrada', 'HU74 incidencia cerrada', 'CLOSED', 'Ana'),
    ('HU74 Orden cerrada', 'HU74 emitir tras orden cerrada', 'ASSIGNED', 'Ana'),
    ('HU74 Cierre automatico', 'HU74 cierre automatico', 'ASSIGNED', 'Ana'),
    ('HU74 Horario apertura', 'HU74 calcular horario de apertura', 'ASSIGNED', 'Ana'),
    ('HU74 Actividad en curso', 'HU74 reparar actividad comenzada', 'ASSIGNED', 'Ana');

INSERT INTO incident (facility_id, creator_id, assignee_id, type, status, description, created_at)
SELECT f.id, creator.id, assignee.id, 'FACILITIES', h.status, h.description, DATEADD('DAY', -10, CURRENT_TIMESTAMP)
FROM hu74_incidents h JOIN facility f ON f.name = h.facility_name
JOIN employee creator ON creator.name = 'Ana' AND creator.role = 'EMPLOYEE'
LEFT JOIN employee assignee ON assignee.name = h.assignee AND assignee.role = 'EMPLOYEE';

INSERT INTO incident_history (incident_id, author_id, change_type, previous_value, new_value, created_at)
SELECT i.id, NULL, 'ASSIGNMENT', NULL, CAST(i.assignee_id AS VARCHAR), i.created_at
FROM incident i JOIN hu74_incidents h ON h.description = i.description WHERE i.assignee_id IS NOT NULL;

INSERT INTO incident_history (incident_id, author_id, change_type, previous_value, new_value, created_at)
SELECT i.id, NULL, 'STATUS', 'OPEN', i.status, i.created_at
FROM incident i JOIN hu74_incidents h ON h.description = i.description WHERE i.status <> 'OPEN';

CREATE LOCAL TEMPORARY TABLE hu74_reservations (nif VARCHAR(20), facility_name VARCHAR(100), start_at TIMESTAMP);
INSERT INTO hu74_reservations
SELECT t.nif, t.facility_name, DATEADD('HOUR', t.start_hour, c.monday)
FROM hu74_clock c CROSS JOIN (VALUES
    ('HU74-EMISION', 'HU74 Emision', 10),
    ('HU74-AMPLIA', 'HU74 Ampliacion', 10),
    ('HU74-CIERRE', 'HU74 Cierre anticipado', 10)
) t(nif, facility_name, start_hour);
INSERT INTO hu74_reservations SELECT 'HU74-CURSO', 'HU74 Actividad en curso', ongoing_start FROM hu74_clock;

INSERT INTO reservation (facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT f.id, h.start_at, 1, m.id FROM hu74_reservations h
JOIN facility f ON f.name = h.facility_name JOIN club_member m ON m.nif = h.nif;

INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, m.id FROM hu74_reservations h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = h.facility_name
JOIN reservation r ON r.facility_id = f.id AND r.organizer_member_id = m.id AND r.start_datetime = h.start_at
WHERE h.nif <> 'HU74-CIERRE';

INSERT INTO voucher_use (voucher_id, facility_id, reservation_id, member_id, used_at, refunded_at)
SELECT v.id, f.id, r.id, m.id, DATEADD('DAY', -7, CURRENT_TIMESTAMP),
       CASE WHEN h.nif = 'HU74-CIERRE' THEN CURRENT_TIMESTAMP ELSE NULL END
FROM hu74_reservations h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = h.facility_name
JOIN reservation r ON r.facility_id = f.id AND r.organizer_member_id = m.id AND r.start_datetime = h.start_at
JOIN voucher_purchase vp ON vp.member_id = m.id JOIN voucher v ON v.purchase_id = vp.id
JOIN voucher_type vt ON vt.id = v.voucher_type_id AND vt.facility_type = f.type;

INSERT INTO course (name, sport, description, start_date, end_date, monday, tuesday, wednesday,
                    thursday, friday, saturday, start_time, end_time, max_places, trainer_id, facility_id)
SELECT t.name, 'Entrenamiento funcional', 'HU74 sesión afectada por reparación', CAST(c.monday AS DATE),
       CAST(c.monday AS DATE), TRUE, FALSE, FALSE, FALSE, FALSE, FALSE,
       t.start_time, t.end_time, 1, e.id, f.id
FROM hu74_clock c CROSS JOIN (VALUES
    ('HU74 Cursillo emision', 'HU74 Emision', TIME '12:00', TIME '13:00'),
    ('HU74 Cursillo ampliacion', 'HU74 Ampliacion', TIME '11:00', TIME '12:00')
) t(name, facility_name, start_time, end_time)
JOIN facility f ON f.name = t.facility_name
JOIN employee e ON e.name = 'Entrenadora HU70' AND e.role = 'TRAINER';

INSERT INTO facility_rental (facility_id, external_customer_id, created_by_employee_id,
    start_datetime, end_datetime, usage_price, compensation_amount, single_use_price, deposit_amount, status, deposit_status)
SELECT f.id, ec.id, admin.id, DATEADD('DAY', t.day_offset, c.monday),
       DATEADD('SECOND', -1, DATEADD('DAY', t.day_offset + 1, c.monday)),
       600, 0, 2, 300, 'CONFIRMED', 'CHARGED'
FROM hu74_clock c CROSS JOIN (VALUES ('HU74 Alquiler', 2), ('HU74 Ampliacion', 1)) t(facility_name, day_offset)
JOIN facility f ON f.name = t.facility_name
JOIN external_customer ec ON ec.tax_id = 'B12345678'
JOIN employee admin ON admin.name = 'Administrador' AND admin.role = 'ADMIN';

INSERT INTO repair_order (incident_id, created_by_employee_id, created_at, starts_at, estimated_end_at, estimated_person_hours)
SELECT i.id, i.assignee_id, DATEADD('DAY', -1, CURRENT_TIMESTAMP),
       DATEADD('HOUR', t.start_hour, DATEADD('DAY', t.day_offset, c.monday)),
       DATEADD('MINUTE', t.end_minute, DATEADD('DAY', t.day_offset, c.monday)), t.hours
FROM hu74_clock c CROSS JOIN (VALUES
    ('HU74 ampliar: reserva cursillo y alquiler', 0, 8, 570, 1.00),
    ('HU74 intervalos: primera incidencia', 1, 10, 660, 1.00),
    ('HU74 intervalos: segunda incidencia', 1, 13, 840, 1.00),
    ('HU74 cerrar sin recuperar cancelaciones', 0, 8, 720, 4.00),
    ('HU74 reasignar orden abierta a Bruno', 2, 8, 600, 2.00)
) t(description, day_offset, start_hour, end_minute, hours)
JOIN incident i ON i.description = t.description;

INSERT INTO repair_order_extension (repair_order_id, created_by_employee_id, created_at, additional_person_hours)
SELECT ro.id, ro.created_by_employee_id, DATEADD('HOUR', -12, CURRENT_TIMESTAMP), 0.50
FROM repair_order ro JOIN incident i ON i.id = ro.incident_id
WHERE i.description = 'HU74 ampliar: reserva cursillo y alquiler';

INSERT INTO repair_order (incident_id, created_by_employee_id, created_at, starts_at, estimated_end_at, estimated_person_hours)
SELECT i.id, i.assignee_id, CURRENT_TIMESTAMP, c.automatic_start, DATEADD('MINUTE', 3, c.automatic_start), 0.05
FROM incident i CROSS JOIN hu74_clock c WHERE i.description = 'HU74 cierre automatico';

INSERT INTO repair_order (incident_id, created_by_employee_id, created_at, starts_at, estimated_end_at, estimated_person_hours, completed_at)
SELECT i.id, i.assignee_id, DATEADD('MINUTE', 470, c.last_open_day), DATEADD('HOUR', 8, c.last_open_day),
       DATEADD('HOUR', 10, c.last_open_day), 2.00, DATEADD('HOUR', 9, c.last_open_day)
FROM incident i CROSS JOIN hu74_clock c WHERE i.description = 'HU74 emitir tras orden cerrada';

INSERT INTO reservation_cancellation (reservation_id, member_id, reason, status, requested_at, resolved_at, repair_order_id)
SELECT r.id, m.id, 'MAINTENANCE', 'COMPLETED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, ro.id
FROM hu74_reservations h JOIN club_member m ON m.nif = h.nif
JOIN facility f ON f.name = h.facility_name
JOIN reservation r ON r.facility_id = f.id AND r.organizer_member_id = m.id AND r.start_datetime = h.start_at
JOIN incident i ON i.facility_id = f.id AND i.description = 'HU74 cerrar sin recuperar cancelaciones'
JOIN repair_order ro ON ro.incident_id = i.id WHERE h.nif = 'HU74-CIERRE';

INSERT INTO voucher_compensation (cancellation_id, voucher_id)
SELECT rc.id, vu.voucher_id FROM reservation_cancellation rc
JOIN voucher_use vu ON vu.reservation_id = rc.reservation_id AND vu.member_id = rc.member_id
JOIN club_member m ON m.id = rc.member_id WHERE m.nif = 'HU74-CIERRE' AND rc.reason = 'MAINTENANCE';

DROP TABLE hu74_reservations;
DROP TABLE hu74_incidents;
DROP TABLE hu74_clock;
DROP TABLE hu74_members;
COMMIT;

-- Socio con datos relacionados para probar la consulta y exportacion de datos.
INSERT INTO club_member (name, birth_date, large_family, iban, nif, data_terms_accepted, created_at)
VALUES ('Berta García', '1995-01-15', FALSE, 'ES9121000418450200051332', '11223344B', TRUE,
        DATEADD('MONTH', -3, CURRENT_TIMESTAMP));

INSERT INTO inscriptions (member_id, course_id, inscription_date, inscription_month)
SELECT id, 2, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
       DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE))
FROM club_member WHERE nif = '11223344B';

INSERT INTO receipt (id, member_id, emission_date, value_date, amount, status)
SELECT 12, id, DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)),
       DATEADD('MONTH', -1, CAST(DATE_TRUNC('MONTH', CURRENT_DATE) AS DATE)), 25.00, 'ACCEPTED'
FROM club_member WHERE nif = '11223344B';

INSERT INTO receipt_course (receipt_id, course_id, amount)
VALUES (12, 2, 25.00);

INSERT INTO voucher_purchase (member_id, purchased_at, subtotal, quantity_discount_pct, member_discount_pct, total_paid)
SELECT m.id, DATEADD('DAY', -15, CURRENT_TIMESTAMP), vt.price, 0, 0, vt.price
FROM club_member m JOIN voucher_type vt ON vt.facility_type = 'GYM' AND vt.included_uses = 5
WHERE m.nif = '11223344B';

INSERT INTO voucher (purchase_id, voucher_type_id, unit_price)
SELECT vp.id, vt.id, vt.price FROM club_member m
JOIN voucher_purchase vp ON vp.member_id = m.id
JOIN voucher_type vt ON vt.facility_type = 'GYM' AND vt.included_uses = 5
WHERE m.nif = '11223344B';

INSERT INTO reservation (facility_id, start_datetime, duration_hours, organizer_member_id)
SELECT 4, DATEADD('HOUR', 9, CAST(DATEADD('DAY', -10, CURRENT_DATE) AS TIMESTAMP)), 1, id
FROM club_member WHERE nif = '11223344B';

INSERT INTO reservation_member (reservation_id, member_id)
SELECT r.id, m.id FROM club_member m JOIN reservation r ON r.organizer_member_id = m.id
WHERE m.nif = '11223344B';

INSERT INTO voucher_use (voucher_id, facility_id, reservation_id, member_id, used_at)
SELECT v.id, r.facility_id, r.id, m.id, DATEADD('DAY', -11, CURRENT_TIMESTAMP)
FROM club_member m JOIN voucher_purchase vp ON vp.member_id = m.id
JOIN voucher v ON v.purchase_id = vp.id JOIN reservation r ON r.organizer_member_id = m.id
WHERE m.nif = '11223344B';

-- Solicitud pendiente fuera de plazo para probar su tramitacion.
INSERT INTO data_deletion_request (member_id, requested_at)
SELECT id, DATEADD('DAY', -8, CURRENT_TIMESTAMP)
FROM club_member WHERE nif = '11223344B';

COMMIT;
