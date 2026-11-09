package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class CreateReservation implements Command<Integer> {

    private final int facilityId;
    private final LocalDateTime start;
    private final int durationHours;
    private final List<Integer> memberIds;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final ReservationGateway reservations =
            Factories.persistence.createReservationGateway();

    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    private final VoucherTypeGateway voucherTypes =
            Factories.persistence.createVoucherTypeGateway();

    public CreateReservation(
            int facilityId,
            LocalDateTime start,
            int durationHours,
            List<Integer> memberIds) {

        if (facilityId <= 0 || start == null || durationHours <= 0) {
            throw new IllegalArgumentException("Invalid reservation data");
        }

        if (memberIds == null || memberIds.isEmpty()
                || memberIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new IllegalArgumentException("Invalid participants");
        }

        if (new HashSet<>(memberIds).size() != memberIds.size()) {
            throw new IllegalArgumentException("Duplicated participants");
        }

        this.facilityId = facilityId;
        this.start = start;
        this.durationHours = durationHours;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {

        // Find the requested facility
        var facility = facilities.findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException(
                        "Facility does not exist"));

        // Check the number of participants
        if (!new CheckReservationParticipants(facilityId, memberIds)
                .execute(conn)) {
            throw new BusinessException(
                    "Invalid number of participants for this facility");
        }

        // Check overlapping reservations
        if (!new IsTimeSlotFree(facilityId, start, durationHours).execute(conn)) {
            throw new BusinessException(
                    "The selected time slot is not available");
        }

        // Enforce the 24-hour restriction
        if (!new CheckReservationCooldown(facilityId, start, memberIds)
                .execute(conn)) {
            throw new BusinessException(
                    "A participant has another reservation within 24 hours");
        }

        // Validate every participant's vouchers
        if (!new CheckReservationVouchers(facilityId, memberIds).execute(conn)) {
            throw new BusinessException(
                    "A participant has no available voucher");
        }

        // Select one available voucher per participant
        Map<Integer, Integer> selectedVouchers = new LinkedHashMap<>();

        for (Integer memberId : memberIds) {
            int voucherId = findAvailableVoucher(
                    memberId,
                    facility.type(),
                    conn
            );

            selectedVouchers.put(memberId, voucherId);
        }

        // Save the reservation
        int reservationId = reservations.add(
                facilityId,
                start,
                durationHours,
                conn
        );

        for (Integer memberId : memberIds) {

            // Link the participant
            int inserted = reservations.addMember(
                    reservationId,
                    memberId,
                    conn
            );

            if (inserted != 1) {
                throw new BusinessException("Could not register participant");
            }

            // Consume one voucher use
            int used = vouchers.addUse(
                    selectedVouchers.get(memberId),
                    facilityId,
                    conn
            );

            if (used != 1) {
                throw new BusinessException("Could not consume voucher use");
            }
        }

        return reservationId;
    }

    private int findAvailableVoucher(
            int memberId,
            String facilityType,
            Connection conn) throws PersistenceException {

        for (var voucher : vouchers.findByMemberId(memberId, conn)) {

            var type = voucherTypes.findById(
                    voucher.voucherTypeId(), conn
            ).orElseThrow(() -> new BusinessException(
                    "Voucher type does not exist"));

            if (!Objects.equals(facilityType, type.facilityType())
                    || type.includedUses() == null
                    || type.includedUses() <= 0) {
                continue;
            }

            long used = vouchers.countUsesByVoucherId(voucher.id(), conn);

            if (used < type.includedUses()) {
                return voucher.id();
            }
        }

        throw new BusinessException(
                "No voucher available for member " + memberId);
    }
}
