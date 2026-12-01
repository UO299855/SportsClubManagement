CREATE TABLE IF NOT EXISTS facility_rental_refund (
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
