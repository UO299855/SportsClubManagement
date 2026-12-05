package clubmanagement.model.entity.creation;

import clubmanagement.db.tdg.member.MemberGateway;
import clubmanagement.db.tdg.voucher.VoucherPurchaseGateway.*;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Member;
import clubmanagement.model.entity.VoucherPurchase;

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
