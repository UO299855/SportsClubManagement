package ips.clubmanagement.model.service.voucher.purchase;

import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.Voucher;
import ips.clubmanagement.model.entity.VoucherPurchase;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface VoucherPurchaseService {
    public record PurchasesSummary(
        Map<FacilityType, Integer> soldByFacility,
        List<VoucherPurchase> purchases,
        List<Voucher> vouchers
    ){}

    Optional<PurchasesSummary> summaryForTimeInterval(LocalDate start, LocalDate end);
}
