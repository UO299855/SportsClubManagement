package clubmanagement.model.service.summary.impl;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.voucher.VoucherUseGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.creation.VoucherUseCreator;
import clubmanagement.model.service.command.Command;
import clubmanagement.model.service.summary.InfoSummaryService.*;


import java.sql.Connection;
import java.time.LocalDate;
import java.util.Optional;

public class UsageSummaryForTimeInterval implements Command<Optional<UsageSummary>> {
    private final static VoucherUseGateway gtw = Factories.persistence.createVoucherUseGateway();

    private final LocalDate end;
    private final LocalDate start;

    public UsageSummaryForTimeInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public Optional<UsageSummary> execute(Connection conn) throws PersistenceException, BusinessException {
        var usages = gtw.findInTimeInterval(start, end, conn);
        if(usages.isEmpty()) return Optional.empty();
        return Optional.of(
                new UsageSummary(
                    usages.stream()
                    .map(dto -> VoucherUseCreator.fromDto(dto, conn))
                    .toList()
                )
        );
    }
}
