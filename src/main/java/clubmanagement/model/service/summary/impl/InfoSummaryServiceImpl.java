package clubmanagement.model.service.summary.impl;

import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.summary.InfoSummaryService;
import clubmanagement.model.service.summary.impl.commands.PurchaseSummaryForTimeInterval;

import java.time.LocalDate;
import java.util.Optional;

public class InfoSummaryServiceImpl implements InfoSummaryService {

    @Override
    public Optional<PurchasesSummary> purchaseSummaryForTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new PurchaseSummaryForTimeInterval(start, end));
    }

    @Override
    public Optional<UsageSummary> usageSummaryForTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new UsageSummaryForTimeInterval(start, end));
    }
}
