DROP TABLE IF EXISTS notification;
DROP TABLE IF EXISTS course;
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

CREATE TABLE team (
                      id INT AUTO_INCREMENT PRIMARY KEY,
                      name VARCHAR(100) NOT NULL
);

CREATE TABLE employee (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          role VARCHAR(20) NOT NULL, -- 'ADMIN', 'EMPLOYEE' or 'TRAINER'
                          is_active BOOLEAN NOT NULL DEFAULT TRUE,
                          vacation_days INT DEFAULT 22,
                          personal_leave_days INT DEFAULT 11,
                          team_id INT,
                          FOREIGN KEY (team_id) REFERENCES team(id)
);

CREATE TABLE facility (
                          id INT AUTO_INCREMENT PRIMARY KEY,
                          name VARCHAR(100) NOT NULL,
                          type VARCHAR(50) NOT NULL, -- e.g., 'POOL', 'TENNIS_COURT'
                          capacity INT NOT NULL DEFAULT 0 CHECK (capacity >= 0),
                          team_id INT NOT NULL,
                          FOREIGN KEY (team_id) REFERENCES team(id)
);

CREATE TABLE member (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL
);

CREATE TABLE course (
                        id INT AUTO_INCREMENT PRIMARY KEY,
                        name VARCHAR(100) NOT NULL,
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
                        CHECK (monday OR tuesday OR wednesday OR thursday OR friday OR saturday),
                        FOREIGN KEY (trainer_id) REFERENCES employee(id),
                        FOREIGN KEY (facility_id) REFERENCES facility(id)
);

-- Weekly schedule patterns (Null means day off)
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

-- Leave and vacation requests
CREATE TABLE leave_request (
                               id INT AUTO_INCREMENT PRIMARY KEY,
                               employee_id INT NOT NULL,
                               start_date DATE NOT NULL,
                               end_date DATE NOT NULL,
                               type VARCHAR(20) NOT NULL,
                               status VARCHAR(20) NOT NULL,
                               FOREIGN KEY (employee_id) REFERENCES employee(id)
);

-- Incidents reported by employees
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

-- Employees who also reported an existing incident
CREATE TABLE incident_reporter (
                                   incident_id INT NOT NULL,
                                   employee_id INT NOT NULL,
                                   PRIMARY KEY (incident_id, employee_id),
                                   FOREIGN KEY (incident_id) REFERENCES incident(id),
                                   FOREIGN KEY (employee_id) REFERENCES employee(id)
);

-- Incident history for traceability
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

-- Incident comments
CREATE TABLE incident_comment (
                                  id INT AUTO_INCREMENT PRIMARY KEY,
                                  incident_id INT NOT NULL,
                                  author_id INT NOT NULL,
                                  content TEXT NOT NULL,
                                  created_at DATETIME NOT NULL,

                                  FOREIGN KEY (incident_id) REFERENCES incident(id),
                                  FOREIGN KEY (author_id) REFERENCES employee(id)
);

-- Notifications for employees involved in incidents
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

-- Pool water measurements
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