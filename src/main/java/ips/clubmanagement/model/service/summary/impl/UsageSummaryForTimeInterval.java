package ips.clubmanagement.model.service.summary.impl;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherUseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.creation.VoucherUseCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.summary.InfoSummaryService.*;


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
