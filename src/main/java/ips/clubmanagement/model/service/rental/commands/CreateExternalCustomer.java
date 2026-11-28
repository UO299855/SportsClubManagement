package ips.clubmanagement.model.service.rental.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.rental.ExternalCustomerGateway.ExternalCustomerDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.rental.ExternalCustomerValidator;
import ips.clubmanagement.model.service.rental.RentalService.ExternalCustomerData;

import java.sql.Connection;

public record CreateExternalCustomer(ExternalCustomerData data) implements Command<Integer> {

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        if (data == null) {
            throw new BusinessException("No se han indicado los datos del tercero.");
        }
        ExternalCustomerValidator.validate(data.legalName(), data.taxId(),
                data.contactEmail(), data.contactPhone());
        var customers = Factories.persistence.createExternalCustomerGateway();
        String taxId = data.taxId().trim();
        if (customers.findByTaxId(taxId, conn).isPresent()) {
            throw new BusinessException("Ya existe un tercero con ese CIF.");
        }
        return customers.add(new ExternalCustomerDto(null, data.legalName().trim(), taxId,
                data.contactEmail().trim(), data.contactPhone().trim()), conn);
    }
}
