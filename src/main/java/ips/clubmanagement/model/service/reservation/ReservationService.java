package ips.clubmanagement.model.service.reservation;

import ips.clubmanagement.model.entity.Reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ips.clubmanagement.model.entity.Reservation;

public interface ReservationService {

    record MemberReservationSummary(
            int id,
            String facilityName,
            String facilityType,
            LocalDateTime start,
            int durationHours,
            Integer organizerMemberId,
            String organizerName,
            List<String> participants
    ) {
        public boolean organizedBy(int memberId) {
            return organizerMemberId != null && organizerMemberId == memberId;
        }
    }

    // Incluye reservas organizadas por el socio y reservas en las que participa.
    List<MemberReservationSummary> findMemberReservationSummaries(int memberId);

    List<Reservation> reservationsForMember(int memberId);
    List<Reservation> reservationsForFacility(int facilityId);
    List<Reservation> reservationsForInterval(LocalDate start, LocalDate end);

    boolean isTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours
    );

    // Check the two-hour limit per facility type in every 24-hour window
    boolean checkReservationTimeLimit(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds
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