package clubmanagement.model.service.summary;

import clubmanagement.model.entity.FacilityType;
import clubmanagement.model.entity.Voucher;
import clubmanagement.model.entity.VoucherPurchase;
import clubmanagement.model.entity.VoucherUse;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface InfoSummaryService {
    public record PurchasesSummary(
        Map<FacilityType, Integer> soldByFacility,
        List<VoucherPurchase> purchases,
        List<Voucher> vouchers
    ){}

    public record UsageSummary (
        List<VoucherUse> uses
    ){}

    Optional<PurchasesSummary> purchaseSummaryForTimeInterval(LocalDate start, LocalDate end);
    Optional<UsageSummary> usageSummaryForTimeInterval(LocalDate start, LocalDate end);
}
