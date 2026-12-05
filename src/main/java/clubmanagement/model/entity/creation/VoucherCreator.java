package clubmanagement.model.entity.creation;

import clubmanagement.db.tdg.voucher.VoucherGateway;
import clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.Voucher;
import clubmanagement.model.entity.VoucherPurchase;

import java.sql.Connection;

public class VoucherCreator {

    private final static VoucherTypeGateway voucherTypeGateway = Factories.persistence.createVoucherTypeGateway();
    private final static VoucherPurchaseGateway voucherPurchaseGateway = Factories.persistence.createVoucherPurchaseGateway();

    public static Voucher fromDto(VoucherGateway.VoucherDto dto, Connection conn) {
        Voucher voucher = new Voucher();
        voucher.setId(dto.id());
        voucher.setUnitPrice(dto.unitPrice());

        var optTypeRecord = voucherTypeGateway.findById(dto.voucherTypeId(), conn);
        if(optTypeRecord.isEmpty()) throw new IllegalArgumentException();
        var type = VoucherTypeCreator.fromDto(optTypeRecord.get());

        var optPurchaseRecord = voucherPurchaseGateway.findById(dto.purchaseId(), conn);
        if(optPurchaseRecord.isEmpty()) throw new IllegalArgumentException();
        var purchase = VoucherPurchaseCreator.fromDto(optPurchaseRecord.get(), conn);


        voucher.setVoucherType(type);
        voucher.setPurchase(purchase);
        return voucher;
    }
}
