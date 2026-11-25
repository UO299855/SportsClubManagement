package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.entity.creation.ReservationCreator;
import ips.clubmanagement.model.service.command.Command;

public class ReservationsForFacility
        implements Command<List<Reservation>> {

    private final static ReservationGateway reservationGateway =
            Factories.persistence.createReservationGateway();

    private final int facilityId;

    public ReservationsForFacility(int facilityId) {
        this.facilityId = facilityId;
    }

    @Override
    public List<Reservation> execute(Connection conn)
            throws PersistenceException, BusinessException {

        new ResolvePendingCancellations().execute(conn);
        List<Reservation> reservations =
                ReservationCreator.fromDtos(
                        reservationGateway.findByFacilityId(
                                facilityId,
                                conn
                        ),
                        conn
                );

        // Una reserva grupal puede aparecer varias veces,
        // una por cada socio participante.
        // Para calcular la ocupacion necesitamos
        // una unica entrada por reserva.

        Map<Integer, Reservation> unique =
                new LinkedHashMap<>();

        for (Reservation reservation : reservations) {
            unique.putIfAbsent(
                    reservation.getId(),
                    reservation
            );
        }

        return List.copyOf(unique.values());
    }
}
