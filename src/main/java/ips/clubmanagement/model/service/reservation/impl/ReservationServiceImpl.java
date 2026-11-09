package ips.clubmanagement.model.service.reservation.impl;

import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForFacility;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForMember;

import java.time.LocalDate;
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

    @Override
    public List<Reservation> reservationsForInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new ReservationsForInteral(start, end));
    }
}
