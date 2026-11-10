package ips.clubmanagement.model.service.voucher.impl;

import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway.VoucherBalanceDto;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.model.service.voucher.commands.FindAllMembers;
import ips.clubmanagement.model.service.voucher.commands.FindAllVoucherTypes;
import ips.clubmanagement.model.service.voucher.commands.FindMemberVoucherBalances;
import ips.clubmanagement.model.service.voucher.commands.PreviewVoucherPurchase;
import ips.clubmanagement.model.service.voucher.commands.PurchaseVouchers;

public class VoucherServiceImpl implements VoucherService {

    @Override
    public List<MemberDto> findAllMembers() {
        return CommandExecutor.execute(
                new FindAllMembers()
        );
    }

    @Override
    public List<VoucherTypeDto> findAllVoucherTypes() {
        return CommandExecutor.execute(
                new FindAllVoucherTypes()
        );
    }

    @Override
    public List<VoucherBalanceDto> findMemberVoucherBalances(int memberId) {
        return CommandExecutor.execute(
                new FindMemberVoucherBalances(memberId)
        );
    }

    @Override
    public PurchasePreview previewPurchase(
            int memberId,
            Map<Integer, Integer> quantities) {

        return CommandExecutor.execute(
                new PreviewVoucherPurchase(
                        memberId,
                        quantities
                )
        );
    }

    @Override
    public PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities) {

        return CommandExecutor.execute(
                new PurchaseVouchers(
                        memberId,
                        quantities
                )
        );
    }
}
