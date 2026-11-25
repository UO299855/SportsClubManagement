package ips.clubmanagement.model.entity.income;

public enum IncomeType {
    VOUCHER_PURCHASE("Compra de bonos"),
    RECEIPT("Cobro de recibos");

    private final String displayName;

    private IncomeType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return this.displayName;
    }
}
