package ips.clubmanagement.model.service.voucher.entity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway.VoucherTypeDto;

public interface VoucherService {

    // Presupuesto: calcula el importe sin registrar la compra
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

    // Resultado de una compra registrada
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

    PurchasePreview previewPurchase(
            int memberId,
            Map<Integer, Integer> quantities
    );

    PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities
    );
}
