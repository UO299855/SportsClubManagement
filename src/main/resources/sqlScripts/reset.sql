-- ==========================================
-- ELIMINAR TABLAS
-- ==========================================

DROP TABLE IF EXISTS idx_facility_rental_status;
DROP TABLE IF EXISTS idx_facility_rental_facility_dates;
DROP TABLE IF EXISTS voucher_compensation;
DROP TABLE IF EXISTS reservation_cancellation;
DROP TABLE IF EXISTS facility_rental_refund;
DROP TABLE IF EXISTS facility_rental;
DROP TABLE IF EXISTS external_customer;
DROP TABLE IF EXISTS data_deletion_request;
DROP TABLE IF EXISTS data_deletion_request;
DROP TABLE IF EXISTS data_rectification_change;
DROP TABLE IF EXISTS data_rectification_request;
DROP TABLE IF EXISTS voucher_compensation;
DROP TABLE IF EXISTS reservation_cancellation;
DROP TABLE IF EXISTS course_session_exception;
DROP TABLE IF EXISTS repair_order_extension;
DROP TABLE IF EXISTS repair_order;
DROP TABLE IF EXISTS voucher_use;
DROP TABLE IF EXISTS reservation_member;
DROP TABLE IF EXISTS reservation;
DROP TABLE IF EXISTS voucher;
DROP TABLE IF EXISTS voucher_purchase;
DROP TABLE IF EXISTS voucher_type;
DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS bank_files;
DROP TABLE IF EXISTS receipt_batch_item;
DROP TABLE IF EXISTS receipt_batch;
DROP TABLE IF EXISTS receipt_course;
DROP TABLE IF EXISTS retroactive_fee;
DROP TABLE IF EXISTS receipt;
DROP TABLE IF EXISTS course_waiting_list;
DROP TABLE IF EXISTS inscriptions;
DROP TABLE IF EXISTS course;
DROP TABLE IF EXISTS app_user;
DROP TABLE IF EXISTS auditor;
DROP TABLE IF EXISTS club_member;
DROP TABLE IF EXISTS member;
DROP TABLE IF EXISTS water_measurement;
DROP TABLE IF EXISTS incident_reporter;
DROP TABLE IF EXISTS incident_comment;
DROP TABLE IF EXISTS incident_history;
DROP TABLE IF EXISTS incident;
DROP TABLE IF EXISTS leave_request;
DROP TABLE IF EXISTS schedule;
DROP TABLE IF EXISTS facility;
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS team;
DROP TABLE IF EXISTS client;
DROP TABLE IF EXISTS MADE_INCOME;
DROP TABLE IF EXISTS FORESEEN_INCOME;


-- ==========================================
-- EQUIPOS
-- ==========================================

CREATE TABLE team (
                      id INT AUTO_INCREMENT PRIMARY KEY,
                      name VARCHAR(100) NOT NULL
);


-- ==========================================
-- EMPLEADOS
-- ==========================================

CREATE TABLE employee (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          role VARCHAR(20) NOT NULL,
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          vacation_days INT DEFAULT 22,
                          personal_leave_days INT DEFAULT 11,
                          team_id INT,
                          FOREIGN KEY (team_id) REFERENCES team(id)
);


-- ==========================================
-- INSTALACIONES
-- ==========================================

CREATE TABLE facility (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          type VARCHAR(50) NOT NULL,
                          capacity INT NOT NULL DEFAULT 0 CHECK (capacity >= 0),
                          alias VARCHAR(50),
                          team_id INT NOT NULL,
                          FOREIGN KEY (team_id) REFERENCES team(id)
);


-- ==========================================
-- SOCIOS
-- ==========================================

CREATE TABLE club_member (
                             id INT AUTO_INCREMENT PRIMARY KEY,
                             name VARCHAR(100) NOT NULL,
                             birth_date DATE,
                             large_family BOOLEAN NOT NULL DEFAULT FALSE,
                             iban VARCHAR(34),
                             nif VARCHAR(20),
                             is_active BOOLEAN NOT NULL DEFAULT TRUE,
                             data_terms_accepted BOOLEAN NOT NULL DEFAULT FALSE,
                             created_at TIMESTAMP DEFAULT NOW()
);

-- ==========================================
-- AUDITORES
-- ==========================================

CREATE TABLE auditor (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         name VARCHAR(100) NOT NULL
);


-- ==========================================
-- CREDENCIALES DE ACCESO
-- Una cuenta pertenece exactamente a un empleado, a un socio o a un auditor.
-- ==========================================

CREATE TABLE app_user (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          username VARCHAR(50) NOT NULL UNIQUE,
                          password_hash VARCHAR(255) NOT NULL,
                          employee_id INT,
                          member_id INT,
                          auditor_id INT,
                          FOREIGN KEY (employee_id) REFERENCES employee(id),
                          FOREIGN KEY (member_id) REFERENCES club_member(id),
                          FOREIGN KEY (auditor_id) REFERENCES auditor(id),
                          CONSTRAINT chk_app_user_principal CHECK (
                              (employee_id IS NOT NULL AND member_id IS NULL AND auditor_id IS NULL)
                              OR (employee_id IS NULL AND member_id IS NOT NULL AND auditor_id IS NULL)
                              OR (employee_id IS NULL AND member_id IS NULL AND auditor_id IS NOT NULL)
                          )
);

-- Solicitudes de rectificación y cambios agrupados en cada solicitud
CREATE TABLE data_deletion_request (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP,
    reviewed_by_employee_id INT,
    FOREIGN KEY (member_id) REFERENCES club_member(id),
    FOREIGN KEY (reviewed_by_employee_id) REFERENCES employee(id),
    UNIQUE (member_id)
);

CREATE TABLE data_rectification_request (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by_employee_id INT,
    reviewed_at TIMESTAMP,
    review_reason VARCHAR(300),
    notification_read_at TIMESTAMP,
    FOREIGN KEY (member_id) REFERENCES club_member(id),
    FOREIGN KEY (reviewed_by_employee_id) REFERENCES employee(id),
    CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    CHECK (status <> 'REJECTED' OR (review_reason IS NOT NULL AND LENGTH(TRIM(review_reason)) > 0))
);

CREATE TABLE data_rectification_change (
    request_id INT NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    original_value VARCHAR(1000),
    proposed_value VARCHAR(1000),
    PRIMARY KEY (request_id, field_name),
    FOREIGN KEY (request_id) REFERENCES data_rectification_request(id)
);


-- ==========================================
-- CURSILLOS
-- ==========================================

CREATE TABLE course (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
                        sport VARCHAR(100) NOT NULL,
                        description TEXT,
                        start_date DATE NOT NULL,
                        end_date DATE NOT NULL,
                        monday BOOLEAN NOT NULL DEFAULT FALSE,
                        tuesday BOOLEAN NOT NULL DEFAULT FALSE,
                        wednesday BOOLEAN NOT NULL DEFAULT FALSE,
                        thursday BOOLEAN NOT NULL DEFAULT FALSE,
                        friday BOOLEAN NOT NULL DEFAULT FALSE,
                        saturday BOOLEAN NOT NULL DEFAULT FALSE,
                        start_time TIME NOT NULL,
                        end_time TIME NOT NULL,
                        max_places INT NOT NULL,
                        trainer_id INT NOT NULL,
                        facility_id INT NOT NULL,
                        CHECK (start_date <= end_date),
                        CHECK (start_time < end_time),
                        CHECK (max_places > 0),
                        CHECK (monday OR tuesday OR wednesday
                            OR thursday OR friday OR saturday),
                        FOREIGN KEY (trainer_id) REFERENCES employee(id),
                        FOREIGN KEY (facility_id) REFERENCES facility(id)
);


-- ==========================================
-- INSCRIPCIONES MENSUALES A CURSILLOS
-- ==========================================

CREATE TABLE inscriptions (
                              id INT AUTO_INCREMENT PRIMARY KEY,
                              member_id INT NOT NULL,
                              course_id INT NOT NULL,
                              inscription_date DATE NOT NULL,
                              inscription_month DATE NOT NULL,
                              active BOOLEAN NOT NULL DEFAULT TRUE,
                              FOREIGN KEY (member_id) REFERENCES club_member(id),
                              FOREIGN KEY (course_id) REFERENCES course(id),
                              UNIQUE (member_id, course_id, inscription_month)
);


-- ==========================================
-- LISTA DE ESPERA DE CURSILLOS
-- ==========================================

CREATE TABLE course_waiting_list (
                                     id INT AUTO_INCREMENT PRIMARY KEY,
                                     member_id INT NOT NULL,
                                     course_id INT NOT NULL,
                                     requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                     assignment_pending BOOLEAN NOT NULL DEFAULT FALSE,
                                     FOREIGN KEY (member_id) REFERENCES club_member(id),
                                     FOREIGN KEY (course_id) REFERENCES course(id),
                                     UNIQUE (member_id, course_id)
);


-- ==========================================
-- TIPOS DE BONOS (HU 35924)
-- ==========================================

CREATE TABLE voucher_type (
                              id INT AUTO_INCREMENT PRIMARY KEY,
                              name VARCHAR(100) NOT NULL,
                              facility_type VARCHAR(50) NOT NULL,
                              price DECIMAL(10,2) NOT NULL CHECK (price >= 0),
                              included_uses INT NOT NULL CHECK (included_uses > 0)
);


-- ==========================================
-- COMPRAS DE BONOS (HU 35924)
-- ==========================================

CREATE TABLE voucher_purchase (
                                  id INT AUTO_INCREMENT PRIMARY KEY,
                                  member_id INT NOT NULL,
                                  purchased_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  subtotal DECIMAL(12,2) NOT NULL CHECK (subtotal >= 0),
                                  quantity_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 0,
                                  member_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 0,
                                  total_paid DECIMAL(12,2) NOT NULL CHECK (total_paid >= 0),
                                  origin VARCHAR(20) NOT NULL DEFAULT 'PURCHASE'
                                      CHECK (origin IN ('PURCHASE', 'COMPENSATION')),

                                  FOREIGN KEY (member_id) REFERENCES club_member(id),

                                  CHECK (quantity_discount_pct BETWEEN 0 AND 100),
                                  CHECK (member_discount_pct BETWEEN 0 AND 100),
                                  CHECK (total_paid <= subtotal)
);


-- ==========================================
-- BONOS COMPRADOS (HU 35924)
-- ==========================================

CREATE TABLE voucher (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         purchase_id INT NOT NULL,
                         voucher_type_id INT NOT NULL,
                         unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),

                         FOREIGN KEY (purchase_id) REFERENCES voucher_purchase(id),
                         FOREIGN KEY (voucher_type_id) REFERENCES voucher_type(id)
);


-- ==========================================
-- JORNADAS
-- ==========================================

CREATE TABLE schedule (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          employee_id INT NOT NULL,
                          start_date DATE NOT NULL,
                          end_date DATE NOT NULL,
                          shift_type VARCHAR(20) NOT NULL,
                          monday_start TIME,
                          tuesday_start TIME,
                          wednesday_start TIME,
                          thursday_start TIME,
                          friday_start TIME,
                          saturday_start TIME,
                          sunday_start TIME,
                          FOREIGN KEY (employee_id) REFERENCES employee(id)
);


-- ==========================================
-- PERMISOS Y VACACIONES
-- ==========================================

CREATE TABLE leave_request (
                               id INT AUTO_INCREMENT PRIMARY KEY,
                               employee_id INT NOT NULL,
                               start_date DATE NOT NULL,
                               end_date DATE NOT NULL,
                               type VARCHAR(20) NOT NULL,   -- VACATION / PERSONAL_LEAVE
                               status VARCHAR(20) NOT NULL, -- PENDING / APPROVED / REJECTED
                               FOREIGN KEY (employee_id) REFERENCES employee(id)
);


-- ==========================================
-- INCIDENCIAS
-- ==========================================

CREATE TABLE incident (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          facility_id INT NOT NULL,
                          creator_id INT NOT NULL,
                          assignee_id INT,
                          type VARCHAR(30) NOT NULL,
                          status VARCHAR(30) NOT NULL,
                          description TEXT NOT NULL,
                          created_at DATETIME NOT NULL,

                          FOREIGN KEY (facility_id) REFERENCES facility(id),
                          FOREIGN KEY (creator_id) REFERENCES employee(id),
                          FOREIGN KEY (assignee_id) REFERENCES employee(id)
);


-- ==========================================
-- ÓRDENES DE REPARACIÓN (HU 36874)
-- ==========================================

CREATE TABLE repair_order (
    id INT AUTO_INCREMENT PRIMARY KEY,
    incident_id INT NOT NULL REFERENCES incident(id),
    created_by_employee_id INT NOT NULL REFERENCES employee(id),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    starts_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estimated_end_at DATETIME,
    estimated_person_hours DECIMAL(10,2) NOT NULL CHECK (estimated_person_hours > 0),
    completed_at DATETIME,
    open_incident_id INT GENERATED ALWAYS AS (CASE WHEN completed_at IS NULL THEN incident_id ELSE NULL END),
    status VARCHAR(20) GENERATED ALWAYS AS
        (CASE WHEN completed_at IS NULL THEN 'OPEN' ELSE 'CLOSED' END),
    CONSTRAINT uq_repair_order_open_incident UNIQUE (open_incident_id),
    CHECK (completed_at >= created_at)
);

CREATE INDEX idx_repair_order_incident_status ON repair_order (incident_id, status);

CREATE TABLE repair_order_extension (
    id INT AUTO_INCREMENT PRIMARY KEY,
    repair_order_id INT NOT NULL REFERENCES repair_order(id),
    created_by_employee_id INT NOT NULL REFERENCES employee(id),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    additional_person_hours DECIMAL(10,2) NOT NULL CHECK (additional_person_hours > 0)
);

CREATE TABLE course_session_exception (
    course_id INT NOT NULL REFERENCES course(id),
    session_date DATE NOT NULL,
    repair_order_id INT NOT NULL REFERENCES repair_order(id),
    recorded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (course_id, session_date)
);


-- ==========================================
-- EMPLEADOS COMUNICANTES
-- ==========================================

CREATE TABLE incident_reporter (
                                   incident_id INT NOT NULL,
                                   employee_id INT NOT NULL,
                                   PRIMARY KEY (incident_id, employee_id),
                                   FOREIGN KEY (incident_id) REFERENCES incident(id),
                                   FOREIGN KEY (employee_id) REFERENCES employee(id)
);


-- ==========================================
-- HISTORIAL DE INCIDENCIAS
-- ==========================================

CREATE TABLE incident_history (
                                  id INT AUTO_INCREMENT PRIMARY KEY,
                                  incident_id INT NOT NULL,
                                  author_id INT,
                                  change_type VARCHAR(30) NOT NULL,
                                  previous_value VARCHAR(100),
                                  new_value VARCHAR(100),
                                  created_at DATETIME NOT NULL,

                                  FOREIGN KEY (incident_id) REFERENCES incident(id),
                                  FOREIGN KEY (author_id) REFERENCES employee(id)
);


-- ==========================================
-- COMENTARIOS DE INCIDENCIAS
-- ==========================================

CREATE TABLE incident_comment (
                                  id INT AUTO_INCREMENT PRIMARY KEY,
                                  incident_id INT NOT NULL,
                                  author_id INT NOT NULL,
                                  content TEXT NOT NULL,
                                  created_at DATETIME NOT NULL,

                                  FOREIGN KEY (incident_id) REFERENCES incident(id),
                                  FOREIGN KEY (author_id) REFERENCES employee(id)
);


-- ==========================================
-- NOTIFICACIONES
-- ==========================================

CREATE TABLE notification (
                              id INT AUTO_INCREMENT PRIMARY KEY,
                              recipient_id INT NOT NULL,
                              incident_id INT NOT NULL,
                              actor_id INT,
                              type VARCHAR(30) NOT NULL,
                              message VARCHAR(500) NOT NULL,
                              created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              read_at DATETIME,

                              FOREIGN KEY (recipient_id) REFERENCES employee(id),
                              FOREIGN KEY (incident_id) REFERENCES incident(id),
                              FOREIGN KEY (actor_id) REFERENCES employee(id)
);


-- ==========================================
-- MEDICIONES DE AGUA
-- ==========================================

CREATE TABLE water_measurement (
                                   id INT AUTO_INCREMENT PRIMARY KEY,
                                   facility_id INT NOT NULL,
                                   employee_id INT NOT NULL,
                                   measured_at DATETIME NOT NULL,

                                   ph DECIMAL(8,2),
                                   free_chlorine DECIMAL(4,2),
                                   alkalinity DECIMAL(6,2),
                                   cyanuric_acid DECIMAL(6,2),
                                   calcium_hardness DECIMAL(6,2),

                                   FOREIGN KEY (facility_id) REFERENCES facility(id),
                                   FOREIGN KEY (employee_id) REFERENCES employee(id)
);


-- ==========================================
-- RECIBOS
-- ==========================================

CREATE TABLE receipt (
                         id INT AUTO_INCREMENT PRIMARY KEY,
                         member_id INT NOT NULL,
                         emission_date DATE NOT NULL,
                         value_date DATE NOT NULL,
                         amount DECIMAL(10,2) NOT NULL,
                         status VARCHAR(20) NOT NULL,
                         claim_count INT NOT NULL DEFAULT 0,
                         CHECK (claim_count >= 0),
                         UNIQUE (member_id, value_date, claim_count),
                         FOREIGN KEY (member_id) REFERENCES club_member(id)
);


-- ==========================================
-- CURSILLOS INCLUIDOS EN CADA RECIBO
-- ==========================================

CREATE TABLE receipt_course (
                                id INT AUTO_INCREMENT PRIMARY KEY,
                                receipt_id INT NOT NULL,
                                course_id INT NOT NULL,
                                amount DECIMAL(10,2) NOT NULL,
                                UNIQUE (receipt_id, course_id),
                                FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE CASCADE,
                                FOREIGN KEY (course_id) REFERENCES course(id)
);


-- ==========================================
-- CUOTAS RETROACTIVAS
-- ==========================================

CREATE TABLE retroactive_fee (
                                 id INT AUTO_INCREMENT PRIMARY KEY,
                                 member_id INT NOT NULL,
                                 course_id INT NOT NULL,
                                 origin_month DATE NOT NULL,
                                 charge_month DATE NOT NULL,
                                 amount DECIMAL(10,2) NOT NULL,
                                 receipt_id INT,
                                 UNIQUE (member_id, course_id, origin_month),
                                 FOREIGN KEY (member_id) REFERENCES club_member(id),
                                 FOREIGN KEY (course_id) REFERENCES course(id),
                                 FOREIGN KEY (receipt_id) REFERENCES receipt(id) ON DELETE CASCADE
);


-- ==========================================
-- LOTES DE COBRO
-- ==========================================

CREATE TABLE receipt_batch (
                               id INT AUTO_INCREMENT PRIMARY KEY,
                               created_at TIMESTAMP NOT NULL
);


CREATE TABLE receipt_batch_item (
                                    batch_id INT NOT NULL,
                                    receipt_id INT NOT NULL,
                                    PRIMARY KEY (batch_id, receipt_id),
                                    UNIQUE (receipt_id),
                                    FOREIGN KEY (batch_id) REFERENCES receipt_batch(id),
                                    FOREIGN KEY (receipt_id) REFERENCES receipt(id)
);


-- ==========================================
-- FICHEROS BANCARIOS GENERADOS
-- ==========================================

CREATE TABLE bank_files (
                            id INT AUTO_INCREMENT PRIMARY KEY,
                            batch_id INT NOT NULL,
                            receipt_id INT NOT NULL,
                            file_name VARCHAR(255) NOT NULL,
                            created_at TIMESTAMP NOT NULL,
                            UNIQUE (receipt_id),
                            FOREIGN KEY (batch_id) REFERENCES receipt_batch(id),
                            FOREIGN KEY (receipt_id) REFERENCES receipt(id)
);


-- ==========================================
-- RESERVAS
-- ==========================================

CREATE TABLE reservation (
     id INT AUTO_INCREMENT PRIMARY KEY,
     facility_id INT NOT NULL,
     start_datetime DATETIME NOT NULL,
     duration_hours INT NOT NULL,
     organizer_member_id INT,

     FOREIGN KEY (facility_id) REFERENCES facility(id),
     CONSTRAINT fk_reservation_organizer
         FOREIGN KEY (organizer_member_id) REFERENCES club_member(id)
);


-- ==========================================
-- SOCIOS PARTICIPANTES EN RESERVAS
-- ==========================================

CREATE TABLE reservation_member (
                                    reservation_id INT NOT NULL,
                                    member_id INT NOT NULL,

                                    PRIMARY KEY (reservation_id, member_id),
                                    FOREIGN KEY (reservation_id) REFERENCES reservation(id),
                                    FOREIGN KEY (member_id) REFERENCES club_member(id)
);

-- ==========================================
-- USOS DE BONOS (HU 35924 / HU 36870)
-- ==========================================

CREATE TABLE voucher_use (
                             id INT AUTO_INCREMENT PRIMARY KEY,
                             voucher_id INT NOT NULL,
                             facility_id INT NOT NULL,
                             reservation_id INT,
                             member_id INT,
                             used_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                             refunded_at DATETIME,

                             FOREIGN KEY (voucher_id) REFERENCES voucher(id),
                             FOREIGN KEY (facility_id) REFERENCES facility(id),
                             CONSTRAINT fk_voucher_use_reservation
                                 FOREIGN KEY (reservation_id) REFERENCES reservation(id),
                             CONSTRAINT fk_voucher_use_member
                                 FOREIGN KEY (member_id) REFERENCES club_member(id),
                             CONSTRAINT uq_voucher_use_reservation_member
                                 UNIQUE (reservation_id, member_id)
);


-- ==========================================
-- ALQUILER DE INSTALACIONES A TERCEROS
--
-- ==========================================

CREATE TABLE external_customer (
                                   id INT AUTO_INCREMENT PRIMARY KEY,
                                   legal_name VARCHAR(150) NOT NULL,
                                   tax_id VARCHAR(30) NOT NULL UNIQUE,
                                   contact_email VARCHAR(150) NOT NULL,
                                   contact_phone VARCHAR(30) NOT NULL,
                                   created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE facility_rental (
                                 id INT AUTO_INCREMENT PRIMARY KEY,
                                 facility_id INT NOT NULL,
                                 external_customer_id INT NOT NULL,
                                 created_by_employee_id INT NOT NULL,
                                 start_datetime DATETIME NOT NULL,
                                 end_datetime DATETIME NOT NULL,
                                 usage_price DECIMAL(10,2) NOT NULL,
                                 compensation_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
                                 single_use_price DECIMAL(10,2) NOT NULL,
                                 deposit_amount DECIMAL(10,2) NOT NULL,
                                 status VARCHAR(30) NOT NULL DEFAULT 'CONFIRMED',
                                 deposit_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
                                 inspection_result VARCHAR(20),
                                 inspected_by_employee_id INT,
                                 closed_at DATETIME,
                                 cancelled_at DATETIME,
                                 cancellation_reason VARCHAR(20),
                                 cancellation_reference_id INT,
                                 created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                 FOREIGN KEY (facility_id) REFERENCES facility(id),
                                 FOREIGN KEY (external_customer_id) REFERENCES external_customer(id),
                                 FOREIGN KEY (created_by_employee_id) REFERENCES employee(id),
                                 FOREIGN KEY (inspected_by_employee_id) REFERENCES employee(id),

                                 CONSTRAINT ck_facility_rental_dates
                                     CHECK (start_datetime < end_datetime),
                                 CONSTRAINT ck_facility_rental_amounts
                                     CHECK (usage_price >= 0 AND compensation_amount >= 0
                                         AND single_use_price >= 0 AND deposit_amount >= 0),
                                 CONSTRAINT ck_facility_rental_status
                                     CHECK (status IN ('CONFIRMED', 'CANCELLED', 'PENDING_INSPECTION', 'COMPLETED')),
                                 CONSTRAINT ck_facility_rental_deposit
                                     CHECK (deposit_status IN ('PENDING', 'NOT_CHARGED', 'CHARGED')),
                                 CONSTRAINT ck_facility_rental_inspection
                                     CHECK (inspection_result IS NULL OR inspection_result IN ('GOOD', 'BAD')),
                                 CONSTRAINT ck_facility_rental_cancellation
                                     CHECK ((status = 'CANCELLED' AND cancelled_at IS NOT NULL
                                         AND cancellation_reason IN ('OBRA', 'CURSO')
                                         AND cancellation_reference_id IS NOT NULL)
                                         OR (status <> 'CANCELLED' AND cancelled_at IS NULL
                                         AND cancellation_reason IS NULL AND cancellation_reference_id IS NULL))
);

CREATE INDEX idx_facility_rental_facility_dates
    ON facility_rental (facility_id, start_datetime, end_datetime);

CREATE INDEX idx_facility_rental_status
    ON facility_rental (status);

CREATE TABLE facility_rental_refund (
    id INT AUTO_INCREMENT PRIMARY KEY,
    rental_id INT NOT NULL UNIQUE REFERENCES facility_rental(id),
    usage_amount DECIMAL(10,2) NOT NULL CHECK (usage_amount >= 0),
    deposit_amount DECIMAL(10,2) NOT NULL CHECK (deposit_amount >= 0),
    requested_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_at DATETIME,
    approved_by_employee_id INT REFERENCES employee(id),
    CHECK ((approved_at IS NULL AND approved_by_employee_id IS NULL)
        OR (approved_at IS NOT NULL AND approved_by_employee_id IS NOT NULL))
);


-- ==========================================
-- SOLICITUDES E HISTORIAL DE CANCELACION (HU 36870)
-- El hecho de solicitar NO elimina la participacion de la reserva.
-- ==========================================

CREATE TABLE reservation_cancellation (
                                          id INT AUTO_INCREMENT PRIMARY KEY,
                                          reservation_id INT NOT NULL,
                                          member_id INT NOT NULL,
                                          reason VARCHAR(20) NOT NULL,
                                          status VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
                                          requested_at TIMESTAMP(9) NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                          resolved_at DATETIME,
                                          repair_order_id INT REFERENCES repair_order(id),
                                          facility_rental_id INT REFERENCES facility_rental(id),

                                          UNIQUE (reservation_id, member_id, reason),
                                          CONSTRAINT ck_reservation_cancellation_repair_order
                                              CHECK (repair_order_id IS NULL OR
                                                  (reason = 'MAINTENANCE' AND status = 'COMPLETED')),
                                          CONSTRAINT ck_reservation_cancellation_facility_rental
                                              CHECK (facility_rental_id IS NULL OR
                                                  (reason = 'THIRD_PARTY' AND status = 'COMPLETED')),
                                          CONSTRAINT fk_reservation_cancellation_reservation
                                              FOREIGN KEY (reservation_id) REFERENCES reservation(id),
                                          CONSTRAINT fk_reservation_cancellation_member
                                              FOREIGN KEY (member_id) REFERENCES club_member(id),
                                          CONSTRAINT ck_reservation_cancellation_reason
                                              CHECK (reason IN ('VOLUNTARY', 'MAINTENANCE', 'COURSE', 'THIRD_PARTY')),
                                          CONSTRAINT ck_reservation_cancellation_status
                                              CHECK (status IN ('REQUESTED', 'COMPLETED', 'WITHDRAWN', 'EXPIRED')),
                                          CONSTRAINT ck_reservation_cancellation_resolved
                                              CHECK ((status = 'REQUESTED' AND resolved_at IS NULL)
                                                  OR (status <> 'REQUESTED' AND resolved_at IS NOT NULL))
);

CREATE TABLE voucher_compensation (
                                      id INT AUTO_INCREMENT PRIMARY KEY,
                                      cancellation_id INT NOT NULL UNIQUE,
                                      voucher_id INT NOT NULL,
                                      created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      FOREIGN KEY (cancellation_id) REFERENCES reservation_cancellation(id),
                                      FOREIGN KEY (voucher_id) REFERENCES voucher(id)
);

CREATE TABLE FORESEEN_INCOME(
    id INT AUTO_INCREMENT PRIMARY KEY,
    type VARCHAR(30) NOT NULL,
    entity_id INT NOT NULL,
    amount DECIMAL(19,2) NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE MADE_INCOME(
    id INT AUTO_INCREMENT PRIMARY KEY,
    foreseen_income_id INT NOT NULL,
    description VARCHAR,
    made_income DECIMAL(19,2),
    made_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY(foreseen_income_id) REFERENCES FORESEEN_INCOME(id)
);

CREATE INDEX idx_reservation_cancellation_reservation
    ON reservation_cancellation (reservation_id, status);

CREATE INDEX idx_reservation_cancellation_member
    ON reservation_cancellation (member_id, reason, status, resolved_at);

COMMIT;
