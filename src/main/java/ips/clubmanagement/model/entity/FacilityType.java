package ips.clubmanagement.model.entity;

public enum FacilityType {

    POOL,
    GYM,
    TENNIS_COURT,
    PADEL,
    FOOTBALL,
    LOCKER_ROOM,
    OTHER;

    public static FacilityType fromString(String value) {
        return FacilityType.valueOf(value);
    }
}
