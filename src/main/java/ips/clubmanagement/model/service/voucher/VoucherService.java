package ips.clubmanagement.model.service.voucher;

import java.math.BigDecimal;
import java.util.Map;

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

    PurchaseResult purchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities
    );
}
