package ips.clubmanagement.model.entity;

public enum Role {
    ADMIN("Administrador"),
    EMPLOYEE("Empleado"),
    TRAINER("Entrenador");

    public final String name;

    Role(String name) {
        this.name = name;
    }
}
