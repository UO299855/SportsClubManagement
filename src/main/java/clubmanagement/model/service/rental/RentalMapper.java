package clubmanagement.model.service.rental;

import clubmanagement.db.tdg.rental.FacilityRentalGateway.RentalDto;
import clubmanagement.model.entity.rental.DepositStatus;
import clubmanagement.model.entity.rental.FacilityRental;
import clubmanagement.model.entity.rental.InspectionResult;
import clubmanagement.model.entity.rental.RentalCancellationReason;
import clubmanagement.model.entity.rental.RentalStatus;

public final class RentalMapper {

    private RentalMapper() {
    }

    public static FacilityRental toEntity(RentalDto dto) {
        return new FacilityRental(
                dto.id(),
                dto.facilityId(),
                dto.facilityName(),
                dto.externalCustomerId(),
                dto.externalCustomerName(),
                dto.createdByEmployeeId(),
                dto.start(),
                dto.end(),
                dto.usagePrice(),
                dto.compensationAmount(),
                dto.singleUsePrice(),
                dto.depositAmount(),
                RentalStatus.valueOf(dto.status()),
                DepositStatus.valueOf(dto.depositStatus()),
                dto.inspectionResult() == null ? null : InspectionResult.valueOf(dto.inspectionResult()),
                dto.inspectedByEmployeeId(),
                dto.closedAt(),
                dto.cancelledAt(),
                dto.cancellationReason() == null
                        ? null : RentalCancellationReason.valueOf(dto.cancellationReason()),
                dto.cancellationReferenceId(),
                dto.refundRequestedAt(),
                dto.refundApprovedAt()
        );
    }
}
