package ips.clubmanagement.model.service.reservation.auditing;

import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;

import java.time.LocalDate;
import java.util.List;

public interface ReservationAuditingService {
    List<BaseReservation> findDuring(LocalDate start, LocalDate end);
}
