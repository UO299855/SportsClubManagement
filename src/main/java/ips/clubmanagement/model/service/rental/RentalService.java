package ips.clubmanagement.model.service.rental;

import ips.clubmanagement.model.entity.rental.ExternalCustomer;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.entity.rental.RentalRefund;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface RentalService {

    record ExternalCustomerData(
            String legalName,
            String taxId,
            String contactEmail,
            String contactPhone
    ) {
    }

    /**
     * Si {@code externalCustomerId} no es nulo se usa ese tercero. En caso
     * contrario se dan de alta los datos indicados en el mismo alquiler.
     */
    record RentalRequest(
            int facilityId,
            LocalDate date,
            Integer externalCustomerId,
            String legalName,
            String taxId,
            String contactEmail,
            String contactPhone,
            int createdByEmployeeId
    ) {
    }

    record RentalPreview(
            BigDecimal dailyPrice,
            BigDecimal singleUsePrice,
            int compensatedUses,
            BigDecimal compensationAmount,
            BigDecimal usagePrice,
            BigDecimal depositAmount,
            int affectedReservations,
            int affectedParticipants,
            List<String> blockingReasons
    ) {
        public boolean canCreate() {
            return blockingReasons == null || blockingReasons.isEmpty();
        }
    }

    List<ExternalCustomer> findAllExternalCustomers();

    int createExternalCustomer(ExternalCustomerData data);

    RentalPreview previewRental(int facilityId, LocalDate date);

    int createRental(RentalRequest request);

    List<FacilityRental> findRentals(Integer facilityId, LocalDate date, RentalStatus status);

    /**
     * Marca como pendientes los alquileres cuyo día ya ha terminado y devuelve
     * los que quedan pendientes de inspección.
     */
    List<FacilityRental> findPendingInspections();

    void inspectRental(int rentalId, boolean goodCondition, int inspectedByEmployeeId);

    void cancelRental(int rentalId, RentalCancellationReason reason, int referenceId);

    int cancelRentalsForFacilityPeriod(int facilityId, LocalDateTime from, LocalDateTime to,
                                       RentalCancellationReason reason, int referenceId);

    List<RentalRefund> findPendingRefunds();

    void approveRefund(int rentalId, int employeeId);
}
