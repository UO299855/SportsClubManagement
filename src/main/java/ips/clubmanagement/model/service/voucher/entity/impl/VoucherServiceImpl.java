package ips.clubmanagement.model.service.voucher.entity.impl;

import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.voucher.entity.VoucherService;
import ips.clubmanagement.model.service.voucher.entity.commands.FindAllMembers;
import ips.clubmanagement.model.service.voucher.entity.commands.FindAllVoucherTypes;
import ips.clubmanagement.model.service.voucher.entity.commands.PreviewVoucherPurchase;
import ips.clubmanagement.model.service.voucher.entity.commands.PurchaseVouchers;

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
