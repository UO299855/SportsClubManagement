package ips.clubmanagement.model.service.voucher.commands;

import java.sql.Connection;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway.VoucherBalanceDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class FindMemberVoucherBalances
        implements Command<List<VoucherBalanceDto>> {

    private final int memberId;

    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    public FindMemberVoucherBalances(int memberId) {
        if (memberId <= 0) {
            throw new IllegalArgumentException("Invalid member id");
        }

        this.memberId = memberId;
    }

    @Override
    public List<VoucherBalanceDto> execute(Connection conn)
            throws PersistenceException {

        if (Factories.persistence.createMemberGateway()
                .findById(memberId, conn).isEmpty()) {

            throw new BusinessException("El socio no existe");
        }

        return vouchers.findBalancesByMemberId(memberId, conn);
    }
}
