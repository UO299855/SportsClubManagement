package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.LocalDateTime;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class IsTimeSlotFree implements Command<Boolean> {

    private final int facilityId;
    private final LocalDateTime start;
    private final int durationHours;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    public IsTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours) {

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                    "ID de instalacion no valido");
        }

        if (start == null) {
            throw new IllegalArgumentException(
                    "La fecha de inicio es obligatoria");
        }

        if (durationHours <= 0) {
            throw new IllegalArgumentException(
                    "La duracion debe ser positiva");
        }

        this.facilityId = facilityId;
        this.start = start;
        this.durationHours = durationHours;
    }

    @Override
    public Boolean execute(Connection conn)
            throws PersistenceException {

        // Comprobar que existe la instalacion
        if (!facilities.exists(facilityId, conn)) {
            throw new BusinessException(
                    "La instalacion no existe");
        }

        // Calcular el final del horario solicitado
        LocalDateTime end = start.plusHours(durationHours);

        // Consultar las reservas de la instalacion
        for (var reservation : reservations.findByFacilityId(facilityId, conn)) {

            LocalDateTime existingStart = reservation.start();

            LocalDateTime existingEnd = existingStart.plusHours(reservation.durationHours());

            // Comprobar si los horarios se solapan
            if (start.isBefore(existingEnd) && existingStart.isBefore(end)) {
                return false;
            }
        }

        // No hay reservas que se solapen
        return true;
    }
}
