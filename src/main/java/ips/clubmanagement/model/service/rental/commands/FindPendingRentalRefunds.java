package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.rental.RentalRefund;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public record FindPendingRentalRefunds() implements Command<List<RentalRefund>> {
    @Override
    public List<RentalRefund> execute(Connection conn) {
        return Factories.persistence.createFacilityRentalGateway().findPendingRefunds(conn).stream()
                .map(refund -> new RentalRefund(refund.id(), refund.rentalId(), refund.externalCustomerName(),
                        refund.facilityName(), refund.usageAmount(), refund.depositAmount(), refund.requestedAt(),
                        refund.cancellationReason() == null ? null : RentalCancellationReason.valueOf(refund.cancellationReason()),
                        refund.cancellationReferenceId()))
                .toList();
    }
}
