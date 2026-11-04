package ips.clubmanagement.model.service.reservation.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class ReservationsForMember implements Command<List<Reservation>> {

    @Override
    public List<Reservation> execute(Connection conn) throws PersistenceException, BusinessException {
        return List.of(

        );
    }
}
