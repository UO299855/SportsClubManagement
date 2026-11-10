package ips.clubmanagement.model.entity;

import lombok.Setter;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Setter
public class Course {

    private Integer id;
    private String name;
    private String sport;
    private String description;

    private LocalDate startDate;
    private LocalDate endDate;
    private Set<DayOfWeek> daysOfWeek = EnumSet.noneOf(DayOfWeek.class);
    private LocalTime startTime;
    private LocalTime endTime;

    private int maxPlaces;
    private Employee trainer;
    private Facility facility;

    public Course() {
    }

    public Integer getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSport() {
        return sport;
    }

    public String getDescription() {
        return description;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Set<DayOfWeek> getDaysOfWeek() {
        return daysOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int getMaxPlaces() {
        return maxPlaces;
    }

    public Employee getTrainer() {
        return trainer;
    }

    public Facility getFacility() {
        return facility;
    }

}
