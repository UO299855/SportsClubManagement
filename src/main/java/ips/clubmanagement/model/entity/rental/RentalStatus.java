package ips.clubmanagement.model.entity.rental;

public enum RentalStatus {
    CONFIRMED("Confirmado"),
    PENDING_INSPECTION("Pendiente de inspección"),
    COMPLETED("Completado"),
    CANCELLED("Cancelado");

    public final String label;

    RentalStatus(String label) {
        this.label = label;
    }
}
