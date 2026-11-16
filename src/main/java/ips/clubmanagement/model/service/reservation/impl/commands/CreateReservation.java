package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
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

    private static final LocalTime OPENING_TIME =
            LocalTime.of(8, 0);

    private static final LocalTime CLOSING_TIME =
            LocalTime.of(20, 0);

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

        if (facilityId <= 0
                || start == null
                || durationHours <= 0) {

            throw new IllegalArgumentException(
                    "Invalid reservation data"
            );
        }

        if (memberIds == null
                || memberIds.isEmpty()
                || memberIds.stream().anyMatch(
                id -> id == null || id <= 0)) {

            throw new IllegalArgumentException(
                    "Invalid participants"
            );
        }

        if (new HashSet<>(memberIds).size()
                != memberIds.size()) {

            throw new IllegalArgumentException(
                    "Duplicated participants"
            );
        }

        this.facilityId = facilityId;
        this.start = start;
        this.durationHours = durationHours;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Integer execute(
            Connection conn) throws PersistenceException {

        // Validate the reservation period
        if (start.getMinute() != 0
                || start.getSecond() != 0
                || start.getNano() != 0) {

            throw new BusinessException(
                    "Reservations must start on the hour (HH:00)"
            );
        }

        if (start.isBefore(LocalDateTime.now())) {

            throw new BusinessException(
                    "The reservation date must be in the future"
            );
        }

        if (durationHours > 2) {

            throw new BusinessException(
                    "A reservation cannot exceed 2 hours"
            );
        }

        LocalDateTime end =
                start.plusHours(durationHours);

        if (start.getDayOfWeek() == DayOfWeek.SUNDAY
                || start.toLocalTime().isBefore(OPENING_TIME)
                || !end.toLocalDate().equals(start.toLocalDate())
                || end.toLocalTime().isAfter(CLOSING_TIME)) {

            throw new BusinessException(
                    "Reservation outside club opening hours"
            );
        }

        // Lock participants and facility before checking availability
        reservations.lockForBooking(
                facilityId,
                memberIds,
                conn
        );

        var facility = facilities.findById(
                facilityId,
                conn
        ).orElseThrow(() -> new BusinessException(
                "Facility does not exist"
        ));

        if (!new CheckReservationParticipants(
                facilityId,
                memberIds
        ).execute(conn)) {

            throw new BusinessException(
                    "Invalid number of participants for this facility"
            );
        }

        if (!new IsTimeSlotFree(
                facilityId,
                start,
                durationHours
        ).execute(conn)) {

            throw new BusinessException(
                    "The selected time slot is not available"
            );
        }

        // Sum reserved time per facility type over rolling 24-hour windows
        if (!new CheckReservationCooldown(
                facilityId,
                start,
                durationHours,
                memberIds
        ).execute(conn)) {

            throw new BusinessException(
                    "A participant exceeds 2 reserved hours within 24 hours "
                            + "for this facility type"
            );
        }

        if (!new CheckReservationVouchers(
                facilityId,
                memberIds
        ).execute(conn)) {

            throw new BusinessException(
                    "A participant has no available voucher"
            );
        }

        Map<Integer, Integer> selectedVouchers =
                new LinkedHashMap<>();

        for (Integer memberId : memberIds) {

            selectedVouchers.put(
                    memberId,
                    findAvailableVoucher(
                            memberId,
                            facility.type(),
                            conn
                    )
            );
        }

        // Save the reservation and consume one use per participant
        int reservationId = reservations.add(
                facilityId,
                start,
                durationHours,
                conn
        );

        // La UI coloca al socio organizador en la primera posición.
        // Registrar este dato permite diferenciar quien organizó
        // y quien participa.
        if (reservations.setOrganizer(
                reservationId,
                memberIds.get(0),
                conn
        ) != 1) {

            throw new BusinessException(
                    "Could not register reservation organizer"
            );
        }

        for (Integer memberId : memberIds) {

            int inserted = reservations.addMember(
                    reservationId,
                    memberId,
                    conn
            );

            if (inserted != 1) {

                throw new BusinessException(
                        "Could not register participant"
                );
            }

            // HU 36870:
            // Registrar el bono usado junto con la reserva
            // y el socio que ha consumido ese uso.
            int used = vouchers.addReservationUse(
                    selectedVouchers.get(memberId),
                    facilityId,
                    reservationId,
                    memberId,
                    conn
            );

            if (used != 1) {

                throw new BusinessException(
                        "Could not consume voucher use"
                );
            }
        }

        return reservationId;
    }

    private int findAvailableVoucher(
            int memberId,
            String facilityType,
            Connection conn) throws PersistenceException {

        for (var voucher : vouchers.findByMemberId(
                memberId,
                conn
        )) {

            var type = voucherTypes.findById(
                    voucher.voucherTypeId(),
                    conn
            ).orElseThrow(() -> new BusinessException(
                    "Voucher type does not exist"
            ));

            if (!Objects.equals(
                    facilityType,
                    type.facilityType()
            )
                    || type.includedUses() == null
                    || type.includedUses() <= 0) {

                continue;
            }

            long used = vouchers.countUsesByVoucherId(
                    voucher.id(),
                    conn
            );

            if (used < type.includedUses()) {
                return voucher.id();
            }
        }

        throw new BusinessException(
                "No voucher available for member " + memberId
        );
    }
}
