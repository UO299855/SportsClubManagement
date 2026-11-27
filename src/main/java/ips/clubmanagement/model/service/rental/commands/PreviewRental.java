package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.rental.RentalPricing;
import ips.clubmanagement.model.service.rental.RentalService;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record PreviewRental(int facilityId, LocalDate date) implements Command<RentalService.RentalPreview> {

    @Override
    public RentalService.RentalPreview execute(Connection conn) throws PersistenceException {
        List<String> blockers = new ArrayList<>();
        BigDecimal daily = RentalPricing.dailyPrice();
        BigDecimal single = RentalPricing.singleUsePrice();
        BigDecimal deposit = RentalPricing.deposit();

        if (date == null) {
            blockers.add("Selecciona una fecha.");
        } else {
            if (!date.isAfter(LocalDate.now())) {
                blockers.add("El alquiler debe ser para una fecha futura.");
            }
            if (date.getDayOfWeek() == DayOfWeek.SUNDAY) {
                blockers.add("No se puede alquilar en domingo.");
            }
        }

        if (facilityId <= 0) {
            blockers.add("Selecciona una instalación.");
        } else if (Factories.persistence.createFacilityGateway().findById(facilityId, conn).isEmpty()) {
            blockers.add("La instalación no existe.");
        }

        int reservations = 0;
        int participants = 0;
        if (blockers.isEmpty()) {
            LocalDateTime from = date.atStartOfDay();
            LocalDateTime to = date.plusDays(1).atStartOfDay();
            var courses = Factories.persistence.createCourseGateway().findByFacilityOn(facilityId, date, conn);
            var courseGateway = Factories.persistence.createCourseGateway();
            if (courses.stream().anyMatch(course -> course.runsOn(date.getDayOfWeek())
                    && !courseGateway.isSessionCancelled(course.id(), date, conn))) {
                blockers.add("La instalación tiene un cursillo ese día.");
            }
            if (Factories.persistence.createRepairOrderGateway()
                    .hasOverlappingForFacility(facilityId, from, to, conn)) {
                blockers.add("La instalación tiene una obra abierta que afecta a ese día.");
            }
            if (Factories.persistence.createFacilityRentalGateway()
                    .hasActiveOverlap(facilityId, from, to, conn)) {
                blockers.add("La instalación ya está alquilada ese día.");
            }
            OverlapCount overlap = overlappingReservations(facilityId, from, to, conn);
            reservations = overlap.reservationIds().size();
            participants = overlap.participants();
        }

        int uses = participants * RentalPricing.COMPENSATION_USES_PER_PARTICIPANT;
        BigDecimal compensation = single.multiply(BigDecimal.valueOf(uses));
        BigDecimal usage = daily.add(compensation);
        return new RentalService.RentalPreview(daily, single, uses, compensation, usage, deposit,
                reservations, participants, List.copyOf(blockers));
    }

    static OverlapCount overlappingReservations(int facilityId, LocalDateTime from, LocalDateTime to,
                                                Connection conn) throws PersistenceException {
        Set<Integer> reservationIds = new HashSet<>();
        int participants = 0;
        for (var reservation : Factories.persistence.createReservationGateway()
                .findByFacilityId(facilityId, conn)) {
            LocalDateTime reservationStart = reservation.start();
            LocalDateTime reservationEnd = reservationStart.plusHours(reservation.durationHours());
            if (reservationStart.isBefore(to) && reservationEnd.isAfter(from)) {
                reservationIds.add(reservation.id());
                participants++;
            }
        }
        return new OverlapCount(reservationIds, participants);
    }

    record OverlapCount(Set<Integer> reservationIds, int participants) {
    }
}