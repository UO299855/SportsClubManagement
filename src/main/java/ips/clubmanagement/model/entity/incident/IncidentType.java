package ips.clubmanagement.model.entity.incident;

public enum IncidentType {
    FACILITIES("Instalaciones"),
    PLATFORM("Plataforma"),
    ECONOMIC("Económica"),
    OTHER("Otro");

    public final String displayName;

    IncidentType(String displayName) {
        this.displayName = displayName;
    }

    @Override
    public String toString() {
        return this.displayName;
    }
}
