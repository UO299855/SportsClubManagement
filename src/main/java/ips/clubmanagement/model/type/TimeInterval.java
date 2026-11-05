package ips.clubmanagement.model.type;

import java.time.LocalTime;

public record TimeInterval(LocalTime startTime, LocalTime endTime) implements Comparable<TimeInterval>{
    public boolean contains(LocalTime time) {
        if (time == null || startTime == null || endTime == null) {
            return false;
        }
        // Does not contain midnight
        if (!startTime.isAfter(endTime)) {
            return !time.isBefore(startTime) && !time.isAfter(endTime);
        }
        // Contains midnight
        return !time.isBefore(startTime) || !time.isAfter(endTime);
    }

    public boolean containsNotLast(LocalTime time) {
        return this.contains(time) && !time.equals(this.endTime);
    }

    @Override
    public int compareTo(TimeInterval o) {
        return this.startTime.compareTo(o.startTime);
    }
}