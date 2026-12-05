package clubmanagement.model.service.voucher.impl;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import clubmanagement.db.tdg.voucher.VoucherGateway.VoucherBalanceDto;
import clubmanagement.model.entity.VoucherUse;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.voucher.VoucherService;
import clubmanagement.model.service.voucher.commands.FindAllMembers;
import clubmanagement.model.service.voucher.commands.FindAllVoucherTypes;
import clubmanagement.model.service.voucher.commands.FindMemberVoucherBalances;
import clubmanagement.model.service.voucher.commands.PreviewVoucherPurchase;
import clubmanagement.model.service.voucher.commands.PurchaseVouchers;
import clubmanagement.model.service.voucher.impl.commands.FindUsagesDuring;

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

    @Override
    public List<VoucherUse> findDuring(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindUsagesDuring(start, end));
    }
}
