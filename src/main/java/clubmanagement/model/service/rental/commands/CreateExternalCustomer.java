package clubmanagement.model.service.rental.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.rental.ExternalCustomerGateway.ExternalCustomerDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.service.command.Command;
import clubmanagement.model.service.rental.ExternalCustomerValidator;
import clubmanagement.model.service.rental.RentalService.ExternalCustomerData;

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
