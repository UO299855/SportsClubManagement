package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.rental.DepositStatus;
import ips.clubmanagement.model.entity.rental.InspectionResult;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InspectRental(int rentalId, boolean goodCondition, int inspectedByEmployeeId)
        implements Command<Void> {

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (rentalId <= 0 || inspectedByEmployeeId <= 0) {
            throw new BusinessException("No se han indicado los datos de la inspección.");
        }
        var employee = Factories.persistence.createEmployeeGateway()
                .findById(inspectedByEmployeeId, conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        if (!Boolean.TRUE.equals(employee.isActive()) || !Role.ADMIN.name().equals(employee.role())) {
            throw new BusinessException("Solo un administrador puede inspeccionar alquileres.");
        }

        var rentals = Factories.persistence.createFacilityRentalGateway();
        if (!rentals.lockById(rentalId, conn)) {
            throw new BusinessException("El alquiler no existe.");
        }
        var rental = rentals.findById(rentalId, conn)
                .orElseThrow(() -> new BusinessException("El alquiler no existe."));
        if (RentalStatus.CANCELLED.name().equals(rental.status())) {
            throw new BusinessException("El alquiler está cancelado y no se puede inspeccionar.");
        }
        if (RentalStatus.COMPLETED.name().equals(rental.status())) {
            throw new BusinessException("El alquiler ya está inspeccionado.");
        }

        LocalDateTime now = LocalDateTime.now();
        if (rental.end().isAfter(now)) {
            throw new BusinessException("Todavía no ha terminado el día del alquiler.");
        }
        if (RentalStatus.CONFIRMED.name().equals(rental.status())) {
            rentals.markDueForInspection(now, conn);
        }

        String inspectionResult = goodCondition ? InspectionResult.GOOD.name() : InspectionResult.BAD.name();
        boolean depositCharged = DepositStatus.CHARGED.name().equals(rental.depositStatus());
        String depositStatus = goodCondition && !depositCharged
                ? DepositStatus.NOT_CHARGED.name() : DepositStatus.CHARGED.name();
        if (rentals.completeInspection(rentalId, inspectionResult, depositStatus,
                inspectedByEmployeeId, now, conn) != 1) {
            throw new BusinessException("No se ha podido registrar la inspección.");
        }
        if (goodCondition && depositCharged) {
            rentals.addRefund(rentalId, BigDecimal.ZERO, rental.depositAmount(), conn);
        }
        return null;
    }
}
