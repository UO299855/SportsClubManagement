DROP TABLE IF EXISTS water_measurement;
DROP TABLE IF EXISTS pool;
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
    role enum('ADMIN', 'EMPLOYEE') NOT NULL, -- 'ADMIN' or 'EMPLOYEE'
    isActive BOOLEAN DEFAULT TRUE,
    vacation_days INT DEFAULT 22,
    personal_leave_days INT DEFAULT 11,
    team_id INT, -- Nullable, as an employee might not be assigned to a team yet
    FOREIGN KEY (team_id) REFERENCES team(id)
);

CREATE TABLE facility (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(50) NOT NULL, -- e.g., 'POOL', 'TENNIS_COURT'
    team_id INT NOT NULL,
    FOREIGN KEY (team_id) REFERENCES team(id)
);

-- Weekly schedule patterns (Null means day off)
CREATE TABLE schedule (
    id INT AUTO_INCREMENT PRIMARY KEY,
    employee_id INT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    shift_type enum('FULL_TIME', 'HALF_TIME') NOT NULL,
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
    type VARCHAR(20) NOT NULL,   -- 'VACATION' or 'PERSONAL_LEAVE'
    status VARCHAR(20) NOT NULL, -- 'PENDING', 'APPROVED', 'REJECTED'
    FOREIGN KEY (employee_id) REFERENCES employee(id)
);

-- Incidents reported by employees
CREATE TABLE incident (
    id INT AUTO_INCREMENT PRIMARY KEY,
    day_created DATE NOT NULL, -- Used to group similar incidents on the same day
    facility_id INT NOT NULL,
    creator_id INT NOT NULL,
    assignee_id INT NOT NULL,
    type enum('FACILITIES', 'PLATFORM', 'ECONOMIC', 'OTHER') NOT NULL,
    status enum('OPEN', 'ASSIGNED', 'PENDING_REPLY', 'CLOSED') NOT NULL, --
    description TEXT,
    created_at DATETIME NOT NULL,
    FOREIGN KEY (facility_id) REFERENCES facility(id),
    FOREIGN KEY (creator_id) REFERENCES employee(id),
    FOREIGN KEY (assignee_id) REFERENCES employee(id)
);

-- Incident history for traceability
CREATE TABLE incident_history (
    id INT AUTO_INCREMENT PRIMARY KEY,
    incident_id INT NOT NULL,
    author_id INT NOT NULL,
    action VARCHAR(100) NOT NULL, -- Describes what changed in the incident
    created_at DATETIME NOT NULL,
    FOREIGN KEY (incident_id) REFERENCES incident(id),
    FOREIGN KEY (author_id) REFERENCES employee(id)
);

CREATE TABLE incident_comment (
    id INT AUTO_INCREMENT PRIMARY KEY,
    incident_id INT NOT NULL,
    author_id INT NOT NULL,
    content TEXT NOT NULL,
    created_at DATETIME NOT NULL,
    FOREIGN KEY (incident_id) REFERENCES incident(id),
    FOREIGN KEY (author_id) REFERENCES employee(id)
);

-- Pool water measurements
CREATE TABLE water_measurement (
    id INT AUTO_INCREMENT PRIMARY KEY,
    facility_id INT NOT NULL,
    measured_at DATETIME NOT NULL,
    ph DECIMAL(4,2),               -- Target: 6.0 to 9.0
    free_chlorine DECIMAL(4,2),    -- Target: > 0.0 and < 5.0
    alkalinity DECIMAL(6,2),       -- Target: 40 to 200
    cyanuric_acid DECIMAL(6,2),    -- Target: < 75
    calcium_hardness DECIMAL(6,2), -- Target: 50 to 899
    FOREIGN KEY (facility_id) REFERENCES facility(id)
);