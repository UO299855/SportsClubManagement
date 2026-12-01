package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.entity.rental.DepositStatus;
import ips.clubmanagement.model.service.command.Command;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDateTime;

public record CancelRental(int rentalId, RentalCancellationReason reason, int referenceId)
        implements Command<Void> {

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        cancelIfActive(conn);
        return null;
    }

    boolean cancelIfActive(Connection conn) throws PersistenceException {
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
            return false;
        }
        if (rentals.cancel(rentalId, reason.name(), referenceId, LocalDateTime.now(), conn) != 1) {
            throw new BusinessException("No se ha podido cancelar el alquiler.");
        }
        var depositAmount = DepositStatus.CHARGED.name().equals(rental.depositStatus())
                ? rental.depositAmount() : BigDecimal.ZERO;
        rentals.addRefund(rentalId, rental.usagePrice(), depositAmount, conn);
        return true;
    }
}
