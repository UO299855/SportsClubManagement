package ips.clubmanagement.model.service.voucher.entity.commands;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.voucher.entity.VoucherService.PurchasePreview;

public class PreviewVoucherPurchase implements Command<PurchasePreview> {

    private final int memberId;
    private final Map<Integer, Integer> quantities;

    public PreviewVoucherPurchase(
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
    public PurchasePreview execute(Connection conn)
            throws PersistenceException {

        return VoucherPurchaseCalculator
                .prepare(memberId, quantities, conn)
                .preview();
    }
}
