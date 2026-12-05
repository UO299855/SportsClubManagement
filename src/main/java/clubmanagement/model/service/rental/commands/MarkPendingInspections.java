package clubmanagement.model.service.rental.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDateTime;

public record MarkPendingInspections() implements Command<Integer> {

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createFacilityRentalGateway()
                .markDueForInspection(LocalDateTime.now(), conn);
    }
}
