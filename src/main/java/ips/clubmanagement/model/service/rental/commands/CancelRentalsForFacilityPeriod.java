package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;

/**
 * Cancela los alquileres activos de una instalación que solapen con el
 * periodo indicado. Se usa cuando aparece una obra o un cursillo.
 */
public record CancelRentalsForFacilityPeriod(
        int facilityId,
        LocalDateTime from,
        LocalDateTime to,
        RentalCancellationReason reason,
        int referenceId
) implements Command<Integer> {

    public CancelRentalsForFacilityPeriod {
        if (facilityId <= 0 || from == null || to == null || !from.isBefore(to)
                || reason == null || referenceId <= 0) {
            throw new IllegalArgumentException("Invalid rental cancellation parameters");
        }
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        var rentals = Factories.persistence.createFacilityRentalGateway();
        int cancelled = 0;
        for (var rental : rentals.findOverlappingActive(facilityId, from, to, conn)) {
            if (rentals.cancel(rental.id(), reason.name(), referenceId, LocalDateTime.now(), conn) == 1) {
                cancelled++;
            }
        }
        return cancelled;
    }
}
