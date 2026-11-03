-- Actualiza una base de datos existente sin borrar sus datos.
-- Aforos de ejemplo para las instalaciones que aun no tienen uno definido.
ALTER TABLE facility ADD COLUMN IF NOT EXISTS capacity INT NOT NULL DEFAULT 0 CHECK (capacity >= 0);
UPDATE facility SET capacity = CASE
    WHEN name = 'Piscina Interior' THEN 30
    WHEN name = 'Piscina Exterior' THEN 50
    WHEN type = 'GYM' THEN 40
    WHEN type = 'TENNIS_COURT' THEN 4
    ELSE 20
END WHERE capacity = 0;
