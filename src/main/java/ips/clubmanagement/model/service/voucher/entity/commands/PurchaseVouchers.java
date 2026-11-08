package ips.clubmanagement.model.service.voucher.entity.commands;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.voucher.entity.VoucherService.PurchaseResult;

public class PurchaseVouchers
        implements Command<PurchaseResult> {

    private final int memberId;
    private final Map<Integer, Integer> quantities;

    // Gateways
    private final VoucherPurchaseGateway purchases =
            Factories.persistence.createVoucherPurchaseGateway();

    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    public PurchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities) {

        VoucherPurchaseCalculator.checkParams(
                memberId,
                quantities
        );

        this.memberId = memberId;
        this.quantities = new LinkedHashMap<>(quantities);
    }

    @Override
    public PurchaseResult execute(Connection conn)
            throws PersistenceException {

        // Calcular el importe y validar los datos
        var plan = VoucherPurchaseCalculator.prepare(
                memberId,
                quantities,
                conn
        );

        var preview = plan.preview();

        // Registrar el importe final y los descuentos
        int purchaseId = purchases.add(
                memberId,
                preview.subtotal(),
                preview.quantityDiscountPct(),
                preview.memberDiscountPct(),
                preview.totalPaid(),
                conn
        );

        // Registrar cada bono individualmente
        for (var line : plan.lines()) {

            for (int i = 0; i < line.quantity(); i++) {

                vouchers.add(
                        purchaseId,
                        line.voucherTypeId(),
                        line.unitPrice(),
                        conn
                );
            }
        }

        return new PurchaseResult(
                purchaseId,
                preview.quantity(),
                preview.subtotal(),
                preview.quantityDiscountPct(),
                preview.memberDiscountPct(),
                preview.totalPaid()
        );
    }
}
