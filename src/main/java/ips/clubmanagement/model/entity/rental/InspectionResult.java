package ips.clubmanagement.model.entity.rental;

public enum InspectionResult {
    GOOD("Buen estado"),
    BAD("Mal estado");

    public final String label;

    InspectionResult(String label) {
        this.label = label;
    }
}
