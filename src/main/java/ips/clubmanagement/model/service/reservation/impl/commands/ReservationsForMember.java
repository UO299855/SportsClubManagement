package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.entity.creation.ReservationCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class ReservationsForMember implements Command<List<Reservation>> {

    private final static ReservationGateway reservationGateway = Factories.persistence.createReservationGateway();

    private final int memberId;

    public ReservationsForMember(int memberId) {
        this.memberId = memberId;
    }

    @Override
    public List<Reservation> execute(Connection conn) throws PersistenceException, BusinessException {
        return ReservationCreator.fromDtos(
                reservationGateway.findByMemberId(memberId, conn),
                conn
        );
    }
}
