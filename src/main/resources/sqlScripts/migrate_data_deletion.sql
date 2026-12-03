-- Aplicar a una base de datos existente creada antes de la funcionalidad de eliminación.
CREATE TABLE IF NOT EXISTS data_deletion_request (
    id INT AUTO_INCREMENT PRIMARY KEY,
    member_id INT NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    resolved_at TIMESTAMP,
    reviewed_by_employee_id INT,
    FOREIGN KEY (member_id) REFERENCES club_member(id),
    FOREIGN KEY (reviewed_by_employee_id) REFERENCES employee(id),
    UNIQUE (member_id)
);

ALTER TABLE data_deletion_request ADD COLUMN IF NOT EXISTS resolved_at TIMESTAMP;
ALTER TABLE data_deletion_request ADD COLUMN IF NOT EXISTS reviewed_by_employee_id INT REFERENCES employee(id);

ALTER TABLE club_member ADD COLUMN IF NOT EXISTS is_active BOOLEAN NOT NULL DEFAULT TRUE;
UPDATE club_member SET is_active = FALSE WHERE id IN (
    SELECT member_id FROM data_deletion_request WHERE resolved_at IS NOT NULL
);
