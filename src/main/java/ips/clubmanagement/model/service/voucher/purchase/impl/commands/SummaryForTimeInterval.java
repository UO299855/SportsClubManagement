package ips.clubmanagement.model.service.voucher.purchase.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.FacilityType;
import ips.clubmanagement.model.entity.VoucherPurchase;
import ips.clubmanagement.model.entity.creation.VoucherCreator;
import ips.clubmanagement.model.entity.creation.VoucherPurchaseCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.voucher.purchase.VoucherPurchaseService.*;
import ips.clubmanagement.util.CollectionsUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.*;

public class SummaryForTimeInterval implements Command<Optional<PurchasesSummary>> {

    private final static VoucherPurchaseGateway purchaseGateway = Factories.persistence.createVoucherPurchaseGateway();
    private final static VoucherTypeGateway typeGateway = Factories.persistence.createVoucherTypeGateway();
    private final static VoucherGateway voucherGateway = Factories.persistence.createVoucherGateway();

    private final LocalDate end;
    private final LocalDate start;

    public SummaryForTimeInterval(LocalDate start, LocalDate end) {
        if(start.isAfter(end)) throw new IllegalArgumentException("Start date must precede end date");
        this.start = start;
        this.end = end;
    }

    @Override
    public Optional<PurchasesSummary> execute(Connection conn) throws PersistenceException, BusinessException {
        var purchases = purchaseGateway
                .findInTimeInterval(start, end, conn)
                .stream()
                .map(dto -> VoucherPurchaseCreator.fromDto(dto, conn))
                .toList();
        if(purchases.isEmpty()) return Optional.empty();

        var voucherTypeIds = purchaseGateway.voucherTypesInTimeInterval(start, end, conn);
        var soldByFacilityType = getSoldByFacilityType(voucherTypeIds, conn);

        var vouchersInInterval = voucherGateway.findByPurchaseIds(
                CollectionsUtil.toSet(purchases, VoucherPurchase::getId),
                conn
        ).stream().map(dto -> VoucherCreator.fromDto(dto, conn))
        .toList();

        return Optional.of(
                new PurchasesSummary(
                        soldByFacilityType,
                        purchases,
                        vouchersInInterval
                )
        );
    }

    private Map<FacilityType, Integer> getSoldByFacilityType(List<Integer> voucherTypeIds, Connection conn) {
        var voucherTypesById = CollectionsUtil.toMap(
                typeGateway.findByIds(voucherTypeIds, conn),
                VoucherTypeGateway.VoucherTypeDto::id
        );

        Map<FacilityType, Integer> soldByFacilityType = new HashMap<>();
        for(var voucherTypeId : voucherTypeIds) {
            FacilityType facilityType = FacilityType.fromString(
                    voucherTypesById.get(voucherTypeId).facilityType()
            );
            var facilityCount = soldByFacilityType.getOrDefault(facilityType, 0);
            soldByFacilityType.put(facilityType, ++facilityCount);
        }
        return soldByFacilityType;
    }
}
