package ips.clubmanagement.model.service.voucher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;

public interface VoucherService {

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

    PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities
    );
}
