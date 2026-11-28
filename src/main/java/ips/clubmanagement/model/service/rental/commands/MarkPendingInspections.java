package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;

public record MarkPendingInspections() implements Command<Integer> {

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createFacilityRentalGateway()
                .markDueForInspection(LocalDateTime.now(), conn);
    }
}
