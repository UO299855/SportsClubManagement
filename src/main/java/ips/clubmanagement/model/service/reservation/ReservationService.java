package ips.clubmanagement.model.service.reservation;

import ips.clubmanagement.model.entity.Reservation;

import java.time.LocalDate;
import java.util.List;

public interface ReservationService {

    List<Reservation> reservationsForMember(int memberId);
    List<Reservation> reservationsForFacility(int facilityId);
    List<Reservation> reservationsForInterval(LocalDate start, LocalDate end);
}
