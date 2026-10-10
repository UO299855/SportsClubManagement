package ips.clubmanagement.model.entity;

public enum Role {

    ADMIN("Admin"),
    EMPLOYEE("Employee");


    private final String name;

    Role(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return this.name;
    }

    public static Role fromString(String str) {
        for(Role value : Role.values()) {
            if(value.name.equalsIgnoreCase(str)) return value;
        }
        // We might want to throw exception in the future...
        return null;
    }
}
