package ips.clubmanagement.model.service.voucher.entity.commands;

import java.sql.Connection;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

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
