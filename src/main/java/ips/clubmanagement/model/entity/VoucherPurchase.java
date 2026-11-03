package ips.clubmanagement.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class VoucherPurchase {

    private Integer id;
    private Member member;
    private LocalDateTime purchasedAt;

    private BigDecimal subtotal;
    private BigDecimal quantityDiscountPct;
    private BigDecimal memberDiscountPct;
    private BigDecimal totalPaid;

    public VoucherPurchase() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Member getMember() {
        return member;
    }

    public void setMember(Member member) {
        this.member = member;
    }

    public LocalDateTime getPurchasedAt() {
        return purchasedAt;
    }

    public void setPurchasedAt(LocalDateTime purchasedAt) {
        this.purchasedAt = purchasedAt;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getQuantityDiscountPct() {
        return quantityDiscountPct;
    }

    public void setQuantityDiscountPct(
            BigDecimal quantityDiscountPct) {
        this.quantityDiscountPct = quantityDiscountPct;
    }

    public BigDecimal getMemberDiscountPct() {
        return memberDiscountPct;
    }

    public void setMemberDiscountPct(
            BigDecimal memberDiscountPct) {
        this.memberDiscountPct = memberDiscountPct;
    }

    public BigDecimal getTotalPaid() {
        return totalPaid;
    }

    public void setTotalPaid(BigDecimal totalPaid) {
        this.totalPaid = totalPaid;
    }
}
