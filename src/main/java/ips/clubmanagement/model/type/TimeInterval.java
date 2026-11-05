package ips.clubmanagement.model.type;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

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

    /**
     * Returns the free sub-intervals of this interval once the given occupied
     * intervals are removed. Overlapping or adjacent occupied intervals are
     * merged, so no empty gaps are returned. Returns an empty list if there is
     * no availability left.
     *
     * @param occupiedIntervals the intervals that are not available
     * @return the free intervals, sorted by start time
     */
    public List<TimeInterval> getFreeIntervals(List<TimeInterval> occupiedIntervals) {
        List<TimeInterval> sortedOccupied = occupiedIntervals.stream()
                .sorted()
                .toList();

        List<TimeInterval> freeIntervals = new ArrayList<>();
        LocalTime freeStart = this.startTime;

        for (TimeInterval occupied : sortedOccupied) {
            LocalTime occupiedStart = occupied.startTime();

            if (occupiedStart.isAfter(freeStart)) {
                LocalTime freeEnd = occupiedStart.isAfter(this.endTime) ? this.endTime : occupiedStart;

                if (freeStart.isBefore(freeEnd)) {
                    freeIntervals.add(new TimeInterval(freeStart, freeEnd));
                }
            }

            if (occupied.endTime().isAfter(freeStart)) {
                freeStart = occupied.endTime();
            }
        }

        if (freeStart.isBefore(this.endTime)) {
            freeIntervals.add(new TimeInterval(freeStart, this.endTime));
        }

        return freeIntervals;
    }
}