package clubmanagement.model.service.reservation.impl.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.reservation.ReservationGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Reservation;
import clubmanagement.model.entity.creation.ReservationCreator;
import clubmanagement.model.service.command.Command;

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
