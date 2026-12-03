package ips.clubmanagement.model.entity.income;

public enum IncomeType {
    VOUCHER_PURCHASE("Compra de bonos"),
    RECEIPT("Cobro de recibos"),
    THIRD_PARTY_RENTAL("Alquiler a terceros"),
    REPAIR_RENTAL("Alquiler cancelado por reparación"),
    RENTAL_REFUND("Devolución de alquiler");

    private final String displayName;

    IncomeType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }
}
