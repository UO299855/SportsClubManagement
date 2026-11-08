package ips.clubmanagement.model.service.voucher.purchase.impl;

import ips.clubmanagement.model.entity.VoucherPurchase;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.voucher.purchase.VoucherPurchaseService;
import ips.clubmanagement.model.service.voucher.purchase.impl.commands.SummaryForTimeInterval;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class VoucherPurchaseServiceImpl implements VoucherPurchaseService {

    @Override
    public Optional<PurchasesSummary> summaryForTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new SummaryForTimeInterval(start, end));
    }
}
