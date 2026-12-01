package ips.clubmanagement.model.service.reservation;

import ips.clubmanagement.model.entity.Reservation;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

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

    enum CancellationStatus {
        REQUESTED, COMPLETED, WITHDRAWN, EXPIRED;

        public static LocalDateTime deadline(LocalDateTime start) {
            return start.minusHours(1);
        }

        public static boolean withinDeadline(LocalDateTime start, LocalDateTime now) {
            return !now.isAfter(deadline(start));
        }
    }

    enum ForcedCancellationReason { MAINTENANCE, COURSE, THIRD_PARTY }

    record ForcedCancellationResult(int cancelledParticipants,
                                    int refundedUses,
                                    int compensationUses) {}

    ForcedCancellationResult forceCancelReservation(
            int reservationId, ForcedCancellationReason reason);

    ForcedCancellationResult forceCancelFacilityReservations(
            int facilityId, LocalDateTime from, LocalDateTime to,
            ForcedCancellationReason reason);

    record CancellationResult(CancellationStatus status,
                              int cancelledParticipants,
                              int refundedUses) {}

    record CancellationOverview(Set<Integer> pendingReservationIds,
                                Set<Integer> groupPendingReservationIds,
                                LocalDateTime blockedUntil) {
        public boolean isPending(int reservationId) {
            return pendingReservationIds.contains(reservationId);
        }

        public boolean hasGroupRequest(int reservationId) {
            return groupPendingReservationIds.contains(reservationId);
        }

        public boolean isBlocked(LocalDateTime now) {
            return blockedUntil != null && now.isBefore(blockedUntil);
        }
    }

    CancellationOverview findCancellationOverview(int memberId);

    int resolvePendingCancellations();

    CancellationResult requestCancellation(int reservationId, int memberId);

    List<MemberReservationSummary> findMemberReservationSummaries(int memberId);

    List<Reservation> reservationsForMember(int memberId);
    List<Reservation> reservationsForFacility(int facilityId);
    List<Reservation> reservationsForInterval(LocalDate start, LocalDate end);

    boolean isTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours
    );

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

    int createReservation(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds
    );
}
