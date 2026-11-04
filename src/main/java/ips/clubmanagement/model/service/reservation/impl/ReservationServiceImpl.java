package ips.clubmanagement.model.service.reservation.impl;

import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForFacility;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForMember;

import java.util.List;

public class ReservationServiceImpl implements ReservationService {

    @Override
    public List<Reservation> reservationsForMember(int memberId) {
        return CommandExecutor.execute(new ReservationsForMember(memberId));
    }

    @Override
    public List<Reservation> reservationsForFacility(int facilityId) {
        return  CommandExecutor.execute(new ReservationsForFacility(facilityId));
    }
}
