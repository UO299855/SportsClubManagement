package ips.clubmanagement.model.entity;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter @Setter
public class Reservation {
    private int id;
    private Member member;
    private Facility facility;
    private LocalDateTime start;
    private int durationHours;
}
