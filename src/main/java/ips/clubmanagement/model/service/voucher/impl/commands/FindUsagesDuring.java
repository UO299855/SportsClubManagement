package ips.clubmanagement.model.service.voucher.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherUseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.VoucherUse;
import ips.clubmanagement.model.entity.creation.VoucherUseCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindUsagesDuring implements Command<List<VoucherUse>> {

    private final static VoucherUseGateway useGateway = Factories.persistence.createVoucherUseGateway();
    private final LocalDate end;
    private final LocalDate start;

    public FindUsagesDuring(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<VoucherUse> execute(Connection conn) throws PersistenceException, BusinessException {
        return useGateway
                .findDuring(start, end, conn)
                .stream()
                .map(d ->VoucherUseCreator.fromDto(d, conn))
                .toList();
    }
}
