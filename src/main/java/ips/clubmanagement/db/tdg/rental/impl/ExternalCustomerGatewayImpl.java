package ips.clubmanagement.db.tdg.rental.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.rental.ExternalCustomerGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class ExternalCustomerGatewayImpl implements ExternalCustomerGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/externalCustomer.properties");

    @Override
    public int add(ExternalCustomerDto customer, Connection conn) throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("externalCustomer.insert"), conn,
                customer.legalName(), customer.taxId(), customer.contactEmail(), customer.contactPhone());
    }

    @Override
    public Optional<ExternalCustomerDto> findById(int id, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(ExternalCustomerDto.class,
                QUERIES.getProperty("externalCustomer.findById"), conn, id).stream().findFirst();
    }

    @Override
    public Optional<ExternalCustomerDto> findByTaxId(String taxId, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(ExternalCustomerDto.class,
                QUERIES.getProperty("externalCustomer.findByTaxId"), conn, taxId).stream().findFirst();
    }

    @Override
    public List<ExternalCustomerDto> findAll(Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(ExternalCustomerDto.class,
                QUERIES.getProperty("externalCustomer.findAll"), conn);
    }
}
