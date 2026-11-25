package ips.clubmanagement.model.service.reservation.impl;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.entity.creation.ReservationCreator;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.reservation.impl.commands.ResolvePendingCancellations;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class ReservationsForInteral implements Command<List<Reservation>> {
    private final LocalDate start;
    private final LocalDate end;

    private final ReservationGateway reservationGateway = Factories.persistence.createReservationGateway();

    public ReservationsForInteral(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<Reservation> execute(Connection conn) throws PersistenceException, BusinessException {
        new ResolvePendingCancellations().execute(conn);
        return ReservationCreator.fromDtos(reservationGateway.findInInterval(start, end, conn), conn);
    }
}
