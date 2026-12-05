package clubmanagement.model.service.voucher.commands;

import java.sql.Connection;
import java.util.List;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

public class FindAllVoucherTypes
        implements Command<List<VoucherTypeDto>> {

    private final VoucherTypeGateway voucherTypes =
            Factories.persistence.createVoucherTypeGateway();

    @Override
    public List<VoucherTypeDto> execute(Connection conn)
            throws PersistenceException {

        return voucherTypes.findAll(conn);
    }
}
