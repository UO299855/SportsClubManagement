package ips.clubmanagement.model.entity;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public class Schedule {

    public static final int MIN_DURATION_DAYS = 7;
    //  All teams must be covered by at least one employee during the next 90 days
    public static final int CHECK_TIME_HORIZON = 90;

    public final static LocalTime OPENING_TIME = LocalTime.of(9,0);
    public final static LocalTime CLOSING_TIME = LocalTime.of(20,0);

    private Integer id;
    private Employee employee;
    private LocalDate startDate;
    private LocalDate endDate;
    private ShiftType shiftType;
    private Map<DayOfWeek, LocalTime> startTimes = new EnumMap<>(DayOfWeek.class);

    public Schedule() {
    }

    public static List<LocalTime> getOpeningTimes() {
        return IntStream.rangeClosed(OPENING_TIME.getHour(), CLOSING_TIME.getHour())
            .mapToObj(h -> LocalTime.of(h, 0))
            .toList();
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public ShiftType getShiftType() {
        return shiftType;
    }

    public void setShiftType(ShiftType shiftType) {
        this.shiftType = shiftType;
    }

    public Map<DayOfWeek, LocalTime> getStartTimes() {
        return startTimes;
    }

    public void setStartTimes(Map<DayOfWeek, LocalTime> startTimes) {
        this.startTimes = startTimes;
    }

    public LocalTime getStartTime(DayOfWeek day) {
        return startTimes.get(day);
    }

    public void setStartTime(DayOfWeek day, LocalTime time) {
        if (time == null) {
            startTimes.remove(day);
        } else {
            startTimes.put(day, time);
        }
    }

    public boolean isDayOff(DayOfWeek day) {
        return !startTimes.containsKey(day);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Schedule other = (Schedule) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Schedule{" +
                "id=" + id +
                ", startDate=" + startDate +
                ", endDate=" + endDate +
                ", shiftType=" + shiftType +
                "}";
    }
}
