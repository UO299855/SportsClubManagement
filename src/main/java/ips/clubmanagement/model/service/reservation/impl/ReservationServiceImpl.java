package ips.clubmanagement.model.service.reservation.impl;

import java.time.LocalDateTime;
import java.util.List;

import ips.clubmanagement.model.entity.Reservation;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.impl.commands.FindMemberReservationSummaries;
import ips.clubmanagement.model.service.reservation.impl.commands.CheckReservationCooldown;
import ips.clubmanagement.model.service.reservation.impl.commands.CheckReservationVouchers;
import ips.clubmanagement.model.service.reservation.impl.commands.CreateReservation;
import ips.clubmanagement.model.service.reservation.impl.commands.CancelReservation;
import ips.clubmanagement.model.service.reservation.impl.commands.ForceCancelReservations;
import ips.clubmanagement.model.service.reservation.impl.commands.FindMemberCancellationOverview;
import ips.clubmanagement.model.service.reservation.impl.commands.IsTimeSlotFree;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForFacility;
import ips.clubmanagement.model.service.reservation.impl.commands.ReservationsForMember;
import ips.clubmanagement.model.service.reservation.impl.commands.ResolvePendingCancellations;

import java.time.LocalDate;

public class ReservationServiceImpl implements ReservationService {

    @Override
    public int resolvePendingCancellations() {
        return CommandExecutor.execute(new ResolvePendingCancellations());
    }

    @Override
    public ForcedCancellationResult forceCancelReservation(
            int reservationId, ForcedCancellationReason reason) {
        return CommandExecutor.execute(new ForceCancelReservations(reservationId, reason));
    }

    @Override
    public ForcedCancellationResult forceCancelFacilityReservations(
            int facilityId, LocalDateTime from, LocalDateTime to,
            ForcedCancellationReason reason) {
        return CommandExecutor.execute(
                new ForceCancelReservations(facilityId, from, to, reason));
    }

    @Override
    public CancellationOverview findCancellationOverview(int memberId) {
        return CommandExecutor.execute(new FindMemberCancellationOverview(memberId));
    }

    @Override
    public CancellationResult requestCancellation(int reservationId, int memberId) {
        return CommandExecutor.execute(new CancelReservation(reservationId, memberId));
    }

    @Override
    public List<MemberReservationSummary> findMemberReservationSummaries(int memberId) {
        return CommandExecutor.execute(new FindMemberReservationSummaries(memberId));
    }

    @Override
    public List<Reservation> reservationsForMember(int memberId) {
        return CommandExecutor.execute(new ReservationsForMember(memberId));
    }

    @Override
    public List<Reservation> reservationsForFacility(int facilityId) {
        return CommandExecutor.execute(
                new ReservationsForFacility(facilityId)
        );
    }

    @Override
    public boolean isTimeSlotFree(
            int facilityId,
            LocalDateTime start,
            int durationHours) {

        return CommandExecutor.execute(
                new IsTimeSlotFree(facilityId, start, durationHours)
        );
    }

    @Override
    public boolean checkReservationTimeLimit(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds) {

        return CommandExecutor.execute(
                new CheckReservationCooldown(
                        facilityId, start, durationHours, memberIds)
        );
    }

    @Override
    public boolean checkReservationVouchers(
            int facilityId,
            List<Integer> memberIds) {

        return CommandExecutor.execute(
                new CheckReservationVouchers(facilityId, memberIds)
        );
    }

    @Override
    public int createReservation(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds) {

        return CommandExecutor.execute(
                new CreateReservation(facilityId, start, durationHours, memberIds)
        );
    }

    @Override
    public List<Reservation> reservationsForInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new ReservationsForInteral(start, end));
    }
}
