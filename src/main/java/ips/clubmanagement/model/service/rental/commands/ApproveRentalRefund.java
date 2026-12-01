package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Role;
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
        rentals.findById(rentalId, conn)
                .orElseThrow(() -> new BusinessException("El alquiler no existe."));
        rentals.findPendingRefund(rentalId, conn)
                .orElseThrow(() -> new BusinessException("No hay una devolución pendiente para este alquiler."));
        if (rentals.approveRefund(rentalId, employeeId, LocalDateTime.now(), conn) != 1) {
            throw new BusinessException("No se ha podido autorizar la devolución.");
        }
        return null;
    }
}
