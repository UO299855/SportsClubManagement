package clubmanagement.model.service.rental.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.factory.Factories;
import clubmanagement.model.entity.rental.FacilityRental;
import clubmanagement.model.entity.rental.RentalStatus;
import clubmanagement.model.service.command.Command;
import clubmanagement.model.service.rental.RentalMapper;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public record FindRentals(Integer facilityId, LocalDate date, RentalStatus status)
        implements Command<List<FacilityRental>> {

    @Override
    public List<FacilityRental> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createFacilityRentalGateway()
                .find(facilityId, date, status == null ? null : status.name(), conn)
                .stream()
                .map(RentalMapper::toEntity)
                .toList();
    }
}
