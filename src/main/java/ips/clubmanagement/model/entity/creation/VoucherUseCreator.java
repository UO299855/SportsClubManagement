package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherUseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Voucher;
import ips.clubmanagement.model.entity.VoucherUse;

import java.sql.Connection;

public class VoucherUseCreator {

    private final static FacilityGateway facilityGateway = Factories.persistence.createFacilityGateway();
    private final static VoucherGateway voucherGateway = Factories.persistence.createVoucherGateway();

    public static VoucherUse fromDto(VoucherUseGateway.VoucherUseDto dto, Connection conn) {
        VoucherUse use = new VoucherUse();
        use.setId(dto.id());
        use.setUsedAt(dto.usedAt());

        var optFacility = facilityGateway.findById(dto.facilityId(), conn);
        if(optFacility.isEmpty()) throw new IllegalArgumentException();
        var optVoucher = voucherGateway.findById(dto.voucherId(), conn);
        if(optVoucher.isEmpty()) throw new IllegalArgumentException();

        Facility facility = FacilityCreator.createFacility(optFacility.get());
        Voucher voucher = VoucherCreator.fromDto(optVoucher.get(), conn);

        use.setFacility(facility);
        use.setVoucher(voucher);

        return use;
    }
}
