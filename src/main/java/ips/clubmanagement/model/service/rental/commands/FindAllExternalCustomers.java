package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.rental.ExternalCustomer;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public record FindAllExternalCustomers() implements Command<List<ExternalCustomer>> {

    @Override
    public List<ExternalCustomer> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createExternalCustomerGateway().findAll(conn).stream()
                .map(dto -> new ExternalCustomer(dto.id(), dto.legalName(), dto.taxId(),
                        dto.contactEmail(), dto.contactPhone()))
                .toList();
    }
}
