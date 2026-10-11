package ips.clubmanagement.model.entity;

public enum ShiftType {
    FULL_TIME(8),
    HALF_TIME(4);

    ShiftType(int durationHours) {
        this.durationHours = durationHours;
    }
    public final int durationHours;
}
