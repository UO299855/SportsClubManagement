package clubmanagement.model.service.voucher.impl.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.voucher.VoucherUseGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.VoucherUse;
import clubmanagement.model.entity.creation.VoucherUseCreator;
import clubmanagement.model.service.command.Command;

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
