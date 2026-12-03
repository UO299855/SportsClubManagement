package ips.clubmanagement.model.service.voucher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway.VoucherBalanceDto;
import ips.clubmanagement.model.entity.VoucherUse;

public interface VoucherService {

    record PurchasePreview(
            long quantity,
            BigDecimal subtotal,
            BigDecimal quantityDiscountPct,
            BigDecimal memberDiscountPct,
            BigDecimal totalPaid
    ) {
        public BigDecimal totalDiscountPct() {
            return quantityDiscountPct.add(memberDiscountPct);
        }
    }

    record PurchaseResult(
            int purchaseId,
            long quantity,
            BigDecimal subtotal,
            BigDecimal quantityDiscountPct,
            BigDecimal memberDiscountPct,
            BigDecimal totalPaid
    ) {
        public BigDecimal totalDiscountPct() {
            return quantityDiscountPct.add(memberDiscountPct);
        }
    }

    List<MemberDto> findAllMembers();

    List<VoucherTypeDto> findAllVoucherTypes();

    List<VoucherBalanceDto> findMemberVoucherBalances(int memberId);

    PurchasePreview previewPurchase(
            int memberId,
            Map<Integer, Integer> quantities
    );

    PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities
    );

    List<VoucherUse> findDuring(LocalDate start, LocalDate end);
}
