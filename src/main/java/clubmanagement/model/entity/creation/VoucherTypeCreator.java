package clubmanagement.model.entity.creation;

import clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import clubmanagement.model.entity.FacilityType;
import clubmanagement.model.entity.VoucherType;

public class VoucherTypeCreator{

    public static VoucherType fromDto(VoucherTypeGateway.VoucherTypeDto dto) {
        VoucherType type = new VoucherType();
        type.setId(dto.id());
        type.setFacilityType(FacilityType.valueOf(dto.facilityType()));
        type.setIncludedUses(dto.includedUses());
        type.setName(dto.name());
        type.setPrice(dto.price());
        return type;
    }
}
