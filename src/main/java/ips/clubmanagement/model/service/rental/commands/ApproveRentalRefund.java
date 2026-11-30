package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;

public record ApproveRentalRefund(int rentalId, int employeeId) implements Command<Void> {
    @Override
    public Void execute(Connection conn) {
        var employee = Factories.persistence.createEmployeeGateway().findById(employeeId, conn)
                .orElseThrow(() -> new BusinessException("El administrador no existe."));
        if (!Boolean.TRUE.equals(employee.isActive()) || !Role.ADMIN.name().equals(employee.role())) {
            throw new BusinessException("Solo un administrador activo puede autorizar devoluciones.");
        }
        var rentals = Factories.persistence.createFacilityRentalGateway();
        if (!rentals.lockById(rentalId, conn)) {
            throw new BusinessException("El alquiler no existe.");
        }
        var rental = rentals.findById(rentalId, conn)
                .orElseThrow(() -> new BusinessException("El alquiler no existe."));
        var refund = rentals.findPendingRefund(rentalId, conn)
                .orElseThrow(() -> new BusinessException("No hay una devolución pendiente para este alquiler."));
        boolean repair = RentalCancellationReason.OBRA.name().equals(rental.cancellationReason());
        var income = Factories.persistence.createIncomeGateway();
        String type = repair ? "REPAIR_RENTAL" : "RENTAL_REFUND";
        if (income.hasRentalRefundIncome(type, rentalId, conn)) {
            throw new BusinessException("La devolución de este alquiler ya está registrada.");
        }
        if (rentals.approveRefund(rentalId, employeeId, LocalDateTime.now(), conn) != 1) {
            throw new BusinessException("No se ha podido autorizar la devolución.");
        }
        int incomeId = income.addRentalRefundIncome(type, rentalId, conn);
        if (refund.usageAmount().signum() > 0) {
            income.addMovement(incomeId, "Registro del cobro previo del alquiler", refund.usageAmount(), conn);
            income.addMovement(incomeId, "Devolución del alquiler", refund.usageAmount().negate(), conn);
        }
        if (refund.depositAmount().signum() > 0) {
            income.addMovement(incomeId, "Registro de la fianza cobrada previamente", refund.depositAmount(), conn);
            income.addMovement(incomeId, "Devolución de la fianza", refund.depositAmount().negate(), conn);
        }
        return null;
    }
}
