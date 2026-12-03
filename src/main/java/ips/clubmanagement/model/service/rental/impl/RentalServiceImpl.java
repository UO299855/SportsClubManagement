package ips.clubmanagement.model.service.rental.impl;

import ips.clubmanagement.model.entity.rental.ExternalCustomer;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.model.service.rental.commands.CancelRental;
import ips.clubmanagement.model.service.rental.commands.CancelRentalsForFacilityPeriod;
import ips.clubmanagement.model.service.rental.commands.CreateExternalCustomer;
import ips.clubmanagement.model.service.rental.commands.CreateRental;
import ips.clubmanagement.model.service.rental.commands.FindAllExternalCustomers;
import ips.clubmanagement.model.service.rental.commands.FindRentals;
import ips.clubmanagement.model.service.rental.commands.InspectRental;
import ips.clubmanagement.model.service.rental.commands.MarkPendingInspections;
import ips.clubmanagement.model.service.rental.commands.PreviewRental;
import ips.clubmanagement.model.service.rental.commands.ApproveRentalRefund;
import ips.clubmanagement.model.service.rental.commands.FindPendingRentalRefunds;
import ips.clubmanagement.model.entity.rental.RentalRefund;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class RentalServiceImpl implements RentalService {

    @Override
    public List<ExternalCustomer> findAllExternalCustomers() {
        return CommandExecutor.execute(new FindAllExternalCustomers());
    }

    @Override
    public int createExternalCustomer(ExternalCustomerData data) {
        return CommandExecutor.execute(new CreateExternalCustomer(data));
    }

    @Override
    public RentalPreview previewRental(int facilityId, LocalDate date) {
        return CommandExecutor.execute(new PreviewRental(facilityId, date));
    }

    @Override
    public int createRental(RentalRequest request) {
        return CommandExecutor.execute(new CreateRental(request));
    }

    @Override
    public List<FacilityRental> findRentals(Integer facilityId, LocalDate date, RentalStatus status) {
        return CommandExecutor.execute(new FindRentals(facilityId, date, status));
    }

    @Override
    public List<FacilityRental> findPendingInspections() {
        CommandExecutor.execute(new MarkPendingInspections());
        return CommandExecutor.execute(new FindRentals(null, null, RentalStatus.PENDING_INSPECTION));
    }

    @Override
    public void inspectRental(int rentalId, boolean goodCondition, int inspectedByEmployeeId) {
        CommandExecutor.execute(new InspectRental(rentalId, goodCondition, inspectedByEmployeeId));
    }

    @Override
    public void cancelRental(int rentalId, RentalCancellationReason reason, int referenceId) {
        CommandExecutor.execute(new CancelRental(rentalId, reason, referenceId));
    }

    @Override
    public int cancelRentalsForFacilityPeriod(int facilityId, LocalDateTime from, LocalDateTime to,
                                              RentalCancellationReason reason, int referenceId) {
        return CommandExecutor.execute(new CancelRentalsForFacilityPeriod(
                facilityId, from, to, reason, referenceId));
    }

    @Override
    public List<RentalRefund> findPendingRefunds() {
        return CommandExecutor.execute(new FindPendingRentalRefunds());
    }

    @Override
    public void approveRefund(int rentalId, int employeeId) {
        CommandExecutor.execute(new ApproveRentalRefund(rentalId, employeeId));
    }
}
