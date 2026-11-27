package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;

public record CancelRental(int rentalId, RentalCancellationReason reason, int referenceId)
        implements Command<Void> {

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (rentalId <= 0) {
            throw new BusinessException("El alquiler no existe.");
        }
        if (reason == null) {
            throw new BusinessException("Indica el motivo de la cancelación.");
        }
        if (referenceId <= 0) {
            throw new BusinessException("Falta la referencia de la cancelación.");
        }
        var rentals = Factories.persistence.createFacilityRentalGateway();
        if (!rentals.lockById(rentalId, conn)) {
            throw new BusinessException("El alquiler no existe.");
        }
        var rental = rentals.findById(rentalId, conn)
                .orElseThrow(() -> new BusinessException("El alquiler no existe."));
        if (RentalStatus.CANCELLED.name().equals(rental.status())
                || RentalStatus.COMPLETED.name().equals(rental.status())) {
            return null;
        }
        if (rentals.cancel(rentalId, reason.name(), referenceId, LocalDateTime.now(), conn) != 1) {
            throw new BusinessException("No se ha podido cancelar el alquiler.");
        }
        return null;
    }
}
