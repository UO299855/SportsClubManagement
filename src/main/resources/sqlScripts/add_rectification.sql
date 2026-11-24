-- Añadir estas tablas a una base de datos existente sin reinicializarla.
CREATE TABLE IF NOT EXISTS data_rectification_request (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    reviewed_by_employee_id INT,
    reviewed_at TIMESTAMP,
    review_reason VARCHAR(300),
    FOREIGN KEY (member_id) REFERENCES club_member(id),
    FOREIGN KEY (reviewed_by_employee_id) REFERENCES employee(id),
    CHECK (status IN ('PENDING', 'ACCEPTED', 'REJECTED')),
    CHECK (status <> 'REJECTED' OR (review_reason IS NOT NULL AND LENGTH(TRIM(review_reason)) > 0))
);

CREATE TABLE IF NOT EXISTS data_rectification_change (
    request_id INT NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    original_value VARCHAR(1000),
    proposed_value VARCHAR(1000),
    PRIMARY KEY (request_id, field_name),
    FOREIGN KEY (request_id) REFERENCES data_rectification_request(id)
);
