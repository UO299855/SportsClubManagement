package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.rental.ExternalCustomerGateway.ExternalCustomerDto;
import ips.clubmanagement.db.tdg.rental.FacilityRentalGateway.RentalDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.rental.DepositStatus;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.rental.ExternalCustomerValidator;
import ips.clubmanagement.model.service.rental.RentalPricing;
import ips.clubmanagement.model.service.rental.RentalService.RentalRequest;
import ips.clubmanagement.model.service.reservation.ReservationService.ForcedCancellationReason;
import ips.clubmanagement.model.service.reservation.impl.commands.ForceCancelReservations;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record CreateRental(RentalRequest request) implements Command<Integer> {

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        validateRequest();
        var employee = Factories.persistence.createEmployeeGateway()
                .findById(request.createdByEmployeeId(), conn)
                .orElseThrow(() -> new BusinessException("El empleado no existe."));
        if (!Boolean.TRUE.equals(employee.isActive()) || !Role.ADMIN.name().equals(employee.role())) {
            throw new BusinessException("Solo un administrador puede crear alquileres.");
        }

        LocalDate date = request.date();
        if (!date.isAfter(LocalDate.now())) {
            throw new BusinessException("El alquiler debe ser para una fecha futura.");
        }
        if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
            throw new BusinessException("No se puede alquilar en domingo.");
        }

        var rentals = Factories.persistence.createFacilityRentalGateway();
        if (!rentals.lockFacility(request.facilityId(), conn)) {
            throw new BusinessException("La instalación no existe.");
        }

        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.plusDays(1).atStartOfDay();
        var courseGateway = Factories.persistence.createCourseGateway();
        var courses = courseGateway.findByFacilityOn(request.facilityId(), date, conn);
        if (courses.stream().anyMatch(course -> course.runsOn(date.getDayOfWeek())
                && !courseGateway.isSessionCancelled(course.id(), date, conn))) {
            throw new BusinessException("La instalación tiene un cursillo ese día.");
        }
        if (Factories.persistence.createRepairOrderGateway()
                .hasOverlappingForFacility(request.facilityId(), from, to, conn)) {
            throw new BusinessException("La instalación tiene una obra abierta que afecta a ese día.");
        }
        if (rentals.hasActiveOverlap(request.facilityId(), from, to, conn)) {
            throw new BusinessException("La instalación ya está alquilada ese día.");
        }

        int customerId = resolveCustomer(conn);
        PreviewRental.OverlapCount overlap =
                PreviewRental.overlappingReservations(request.facilityId(), from, to, conn);
        int uses = overlap.participants() * RentalPricing.COMPENSATION_USES_PER_PARTICIPANT;
        BigDecimal singleUsePrice = RentalPricing.singleUsePrice();
        BigDecimal compensation = singleUsePrice.multiply(BigDecimal.valueOf(uses));
        BigDecimal usagePrice = RentalPricing.dailyPrice().add(compensation);

        int rentalId = rentals.add(new RentalDto(
                null,
                request.facilityId(),
                null,
                customerId,
                null,
                request.createdByEmployeeId(),
                from,
                date.atTime(23, 59, 59),
                usagePrice,
                compensation,
                singleUsePrice,
                RentalPricing.deposit(),
                RentalStatus.CONFIRMED.name(),
                DepositStatus.CHARGED.name(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        ), conn);

        var result = new ForceCancelReservations(request.facilityId(), from, to,
                ForcedCancellationReason.THIRD_PARTY, rentalId).execute(conn);
        if (result.cancelledParticipants() != overlap.participants()) {
            throw new BusinessException("No se han podido compensar todas las reservas afectadas. "
                    + "El alquiler no se ha creado.");
        }
        return rentalId;
    }

    private int resolveCustomer(Connection conn) throws PersistenceException {
        var customers = Factories.persistence.createExternalCustomerGateway();
        if (request.externalCustomerId() != null) {
            return customers.findById(request.externalCustomerId(), conn)
                    .orElseThrow(() -> new BusinessException("El tercero seleccionado no existe."))
                    .id();
        }
        ExternalCustomerValidator.validate(request.legalName(), request.taxId(),
                request.contactEmail(), request.contactPhone());
        String taxId = request.taxId().trim();
        if (customers.findByTaxId(taxId, conn).isPresent()) {
            throw new BusinessException("Ya existe un tercero con ese CIF. Selecciónalo de la lista.");
        }
        return customers.add(new ExternalCustomerDto(null, request.legalName().trim(), taxId,
                request.contactEmail().trim(), request.contactPhone().trim()), conn);
    }

    private void validateRequest() {
        if (request == null) {
            throw new BusinessException("No se han indicado los datos del alquiler.");
        }
        if (request.facilityId() <= 0) {
            throw new BusinessException("Selecciona una instalación.");
        }
        if (request.date() == null) {
            throw new BusinessException("Selecciona una fecha.");
        }
        if (request.createdByEmployeeId() <= 0) {
            throw new BusinessException("No hay un administrador identificado.");
        }
    }
}
