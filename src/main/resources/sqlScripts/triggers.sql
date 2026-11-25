-- Recibo generado => ingreso previsto (y ganado si ya nace pagado)
CREATE TRIGGER trg_receipt_ai AFTER INSERT ON receipt
    FOR EACH ROW
BEGIN
    INSERT INTO foreseen_income (income_type, entity_id, amount)
    VALUES ('RECEIPT', NEW.id, NEW.amount);

    IF NEW.status = 'ACCEPTED' THEN
        INSERT INTO made_income (foreseen_income_id, amount, description)
    SELECT id, NEW.amount, 'Cobro de recibo'
    FROM foreseen_income
    WHERE income_type = 'RECEIPT' AND entity_id = NEW.id;
END IF;
END;

-- Recibo cobrado => ingreso ganado
CREATE TRIGGER trg_receipt_au AFTER UPDATE ON receipt
    FOR EACH ROW
BEGIN
    IF OLD.status <> 'ACCEPTED' AND NEW.status = 'ACCEPTED' THEN
        INSERT INTO made_income (foreseen_income_id, amount, description)
    SELECT id, NEW.amount, 'Cobro de recibo'
    FROM foreseen_income
    WHERE income_type = 'RECEIPT' AND entity_id = NEW.id;
END IF;
END;

-- Compra de bono => previsto y ganado a la vez
CREATE TRIGGER trg_voucher_purchase_ai AFTER INSERT ON voucher_purchase
    FOR EACH ROW
BEGIN
    IF NEW.origin = 'PURCHASE' THEN
        INSERT INTO foreseen_income (income_type, entity_id, amount)
        VALUES ('VOUCHER_PURCHASE', NEW.id, NEW.total_paid);

    INSERT INTO made_income (foreseen_income_id, amount, description)
    SELECT id, NEW.total_paid, 'Compra de bono'
    FROM foreseen_income
    WHERE income_type = 'VOUCHER_PURCHASE' AND entity_id = NEW.id;
END IF;
END;