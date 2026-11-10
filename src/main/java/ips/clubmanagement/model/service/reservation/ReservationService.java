package ips.clubmanagement.model.service.reservation;

import ips.clubmanagement.model.entity.Reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ips.clubmanagement.model.entity.Reservation;

public interface ReservationService {

    List<Reservation> reservationsForMember(int memberId);
    List<Reservation> reservationsForFacility(int facilityId);
    List<Reservation> reservationsForInterval(LocalDate start, LocalDate end);

    boolean isTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours
    );

    boolean checkReservationVouchers(
            int facilityId,
            List<Integer> memberIds
    );

    // Save a reservation and consume voucher uses
    int createReservation(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds
    );
}
