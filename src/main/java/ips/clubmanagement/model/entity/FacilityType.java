package ips.clubmanagement.model.entity;

public enum FacilityType {
    POOL("Pool"),
    GYM("Gym"),
    TENNIS_COURT("Tennis court"),
    LOCKER_ROOM("Locker room"),
    OTHER ("Other");

    private final String name;
    @Override
    public String toString() {
        return this.name;
    }

    FacilityType(String name) {
        this.name = name;
    }

    public static FacilityType fromString(String str) {
        for(FacilityType value : FacilityType.values()) {
            if(value.name.equalsIgnoreCase(str)) return value;
        }
        return FacilityType.OTHER;
    }
}
