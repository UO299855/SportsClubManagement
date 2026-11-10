package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway.*;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.VoucherPurchase;

import java.sql.Connection;

public class VoucherPurchaseCreator {

    private final static MemberGateway memberGateway = Factories.persistence.createMemberGateway();

    public static VoucherPurchase fromDto(VoucherPurchaseDto dto, Connection conn) {
        var optMember = memberGateway.findById(dto.memberId(), conn);
        if(optMember.isEmpty()) return null;

        return fromDto(
                dto,
                MemberCreator.fromDto(optMember.get())
        );
    }

    public static VoucherPurchase fromDto(VoucherPurchaseDto dto, Member member) {
        VoucherPurchase purchase = new VoucherPurchase();
        purchase.setId(dto.id());
        purchase.setMember(member);
        purchase.setMemberDiscountPct(dto.memberDiscountPct());
        purchase.setPurchasedAt(dto.purchasedAt());
        purchase.setQuantityDiscountPct(dto.quantityDiscountPct());
        purchase.setSubtotal(dto.subtotal());
        purchase.setTotalPaid(dto.totalPaid());
        return purchase;
    }
}
