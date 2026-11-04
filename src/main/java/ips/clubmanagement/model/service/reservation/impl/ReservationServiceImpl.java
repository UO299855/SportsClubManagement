package ips.clubmanagement.model.service.reservation.impl;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.reservation.ReservationService;

import java.util.List;

public class ReservationServiceImpl implements ReservationService {

    @Override
    public List<Reservation> reservationsForMember(Member member) {
        return List.of();
    }
}
