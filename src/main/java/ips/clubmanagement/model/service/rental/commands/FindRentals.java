package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.RentalStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.rental.RentalMapper;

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
