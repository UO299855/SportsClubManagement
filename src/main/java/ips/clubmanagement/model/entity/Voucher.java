package ips.clubmanagement.model.entity;

import java.math.BigDecimal;

public class Voucher {

    private Integer id;
    private VoucherPurchase purchase;
    private VoucherType voucherType;
    private BigDecimal unitPrice;

    public Voucher() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public VoucherPurchase getPurchase() {
        return purchase;
    }

    public void setPurchase(VoucherPurchase purchase) {
        this.purchase = purchase;
    }

    public VoucherType getVoucherType() {
        return voucherType;
    }

    public void setVoucherType(VoucherType voucherType) {
        this.voucherType = voucherType;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }
}
