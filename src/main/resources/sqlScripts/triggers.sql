-- Recibo generado => ingreso previsto (y ganado si ya nace cobrado)
-- Recibo cobrado   => ingreso ganado
DROP TRIGGER IF EXISTS trg_receipt;
CREATE TRIGGER trg_receipt AFTER INSERT, UPDATE ON receipt
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.ReceiptTrigger";

-- Compra de bono => ingreso previsto y ganado a la vez
DROP TRIGGER IF EXISTS trg_voucher_purchase;
CREATE TRIGGER trg_voucher_purchase AFTER INSERT ON voucher_purchase
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.VoucherPurchaseTrigger";