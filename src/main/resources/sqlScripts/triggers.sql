-- Recibo generado => ingreso previsto (y ganado si ya nace cobrado)
-- Recibo cobrado   => ingreso ganado
DROP TRIGGER IF EXISTS trg_receipt;
CREATE TRIGGER trg_receipt AFTER INSERT, UPDATE ON receipt
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.ReceiptTrigger";

-- Compra de bono => ingreso previsto y ganado a la vez
DROP TRIGGER IF EXISTS trg_voucher_purchase;
CREATE TRIGGER trg_voucher_purchase AFTER INSERT ON voucher_purchase
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.VoucherPurchaseTrigger";

-- Alquiler a terceros => ingreso previsto al crearse y realizado al finalizarlo
DROP TRIGGER IF EXISTS trg_facility_rental_income;
CREATE TRIGGER trg_facility_rental_income AFTER INSERT, UPDATE ON facility_rental
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.FacilityRentalIncomeTrigger";

DROP TRIGGER IF EXISTS trg_facility_rental_refund_income;
CREATE TRIGGER trg_facility_rental_refund_income AFTER UPDATE ON facility_rental_refund
    FOR EACH ROW CALL "ips.clubmanagement.db.trigger.income.FacilityRentalRefundTrigger";
