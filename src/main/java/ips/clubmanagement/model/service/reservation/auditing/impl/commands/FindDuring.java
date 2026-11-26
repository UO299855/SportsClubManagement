package ips.clubmanagement.model.service.reservation.auditing.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.reservation.auditing.BaseReservation;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindDuring implements Command<List<BaseReservation>> {

    private final LocalDate start;
    private final LocalDate end;

    public FindDuring(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<BaseReservation> execute(Connection conn) throws PersistenceException, BusinessException {
        return List.of();
    }
}
