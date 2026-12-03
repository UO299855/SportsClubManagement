package ips.clubmanagement.model.service.reservation.impl.commands;

import java.sql.Connection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;

public class CheckReservationVouchers implements Command<Boolean> {

    private final int facilityId;
    private final List<Integer> memberIds;

    private final FacilityGateway facilities =
            Factories.persistence.createFacilityGateway();

    private final MemberGateway members =
            Factories.persistence.createMemberGateway();

    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    private final VoucherTypeGateway voucherTypes =
            Factories.persistence.createVoucherTypeGateway();

    public CheckReservationVouchers(
            int facilityId,
            List<Integer> memberIds) {

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                    "Identificador de instalacion no valido");
        }

        if (memberIds == null || memberIds.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes indicar al menos un socio");
        }

        for (Integer memberId : memberIds) {
            if (memberId == null || memberId <= 0) {
                throw new IllegalArgumentException(
                        "Identificador de socio no valido");
            }
        }

        if (new HashSet<>(memberIds).size() != memberIds.size()) {
            throw new IllegalArgumentException(
                    "No se puede repetir un socio en la reserva");
        }

        this.facilityId = facilityId;
        this.memberIds = List.copyOf(memberIds);
    }

    @Override
    public Boolean execute(Connection conn) throws PersistenceException {

        var facility = facilities.findById(facilityId, conn)
                .orElseThrow(() -> new BusinessException(
                        "La instalacion no existe"));

        for (Integer memberId : memberIds) {

            if (members.findById(memberId, conn).isEmpty()) {
                throw new BusinessException(
                        "El socio no existe: " + memberId);
            }

            boolean hasAvailableVoucher = false;

            for (var voucher : vouchers.findByMemberId(memberId, conn)) {

                var type = voucherTypes.findById(
                        voucher.voucherTypeId(), conn
                ).orElseThrow(() -> new BusinessException(
                        "El tipo de bono no existe"));

                if (!Objects.equals(facility.type(), type.facilityType())) {
                    continue;
                }

                if (type.includedUses() == null || type.includedUses() <= 0) {
                    continue;
                }

                long usedUses = vouchers.countUsesByVoucherId(
                        voucher.id(), conn
                );

                long bonusUses = vouchers.countCompensationUsesByVoucherId(
                        voucher.id(), conn
                );

                if (usedUses < type.includedUses() + bonusUses) {
                    hasAvailableVoucher = true;
                    break;
                }
            }

            if (!hasAvailableVoucher) {
                return false;
            }
        }

        return true;
    }
}
