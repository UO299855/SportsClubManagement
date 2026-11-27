package ips.clubmanagement.db.tdg.rental;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface ExternalCustomerGateway {

    record ExternalCustomerDto(
            Integer id,
            String legalName,
            String taxId,
            String contactEmail,
            String contactPhone
    ) {
    }

    int add(ExternalCustomerDto customer, Connection conn) throws PersistenceException;

    Optional<ExternalCustomerDto> findById(int id, Connection conn) throws PersistenceException;

    Optional<ExternalCustomerDto> findByTaxId(String taxId, Connection conn) throws PersistenceException;

    List<ExternalCustomerDto> findAll(Connection conn) throws PersistenceException;
}
