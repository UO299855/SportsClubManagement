package ips.clubmanagement.model.entity.rental;

public enum DepositStatus {
    PENDING("Pendiente"),
    NOT_CHARGED("No cobrada"),
    CHARGED("Cobrada");

    public final String label;

    DepositStatus(String label) {
        this.label = label;
    }
}
