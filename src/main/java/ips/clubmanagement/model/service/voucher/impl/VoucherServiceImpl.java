package ips.clubmanagement.model.service.voucher.impl;

import java.util.Map;

import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.model.service.voucher.commands.PurchaseVouchers;

public class VoucherServiceImpl implements VoucherService {

    @Override
    public PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities) {

        return CommandExecutor.execute(
                new PurchaseVouchers(memberId, quantities)
        );
    }
}
