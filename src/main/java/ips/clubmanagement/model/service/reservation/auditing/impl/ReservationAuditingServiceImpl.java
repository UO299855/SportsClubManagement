package ips.clubmanagement.model.service.reservation.auditing.impl;

import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.reservation.auditing.ReservationAuditingService;
import ips.clubmanagement.model.service.reservation.auditing.impl.commands.FindDuring;

import java.time.LocalDate;
import java.util.List;

public class ReservationAuditingServiceImpl implements ReservationAuditingService {
    @Override
    public List<BaseReservation> findDuring(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindDuring(start, end));
    }
}
