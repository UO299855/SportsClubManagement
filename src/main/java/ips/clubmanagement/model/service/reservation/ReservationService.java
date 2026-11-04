package ips.clubmanagement.model.service.reservation;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.Reservation;

import java.util.List;

public interface ReservationService {

    List<Reservation> reservationsForMember(int memberId);
    List<Reservation> reservationsForFacility(int facilityId);
}
