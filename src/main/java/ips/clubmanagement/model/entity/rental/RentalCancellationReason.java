package ips.clubmanagement.model.entity.rental;

public enum RentalCancellationReason {
    OBRA("Obra"),
    CURSO("Curso");

    public final String label;

    RentalCancellationReason(String label) {
        this.label = label;
    }
}
