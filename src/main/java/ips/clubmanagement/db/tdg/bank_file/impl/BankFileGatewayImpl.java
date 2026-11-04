package ips.clubmanagement.db.tdg.bank_file.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.bank_file.BankFileGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class BankFileGatewayImpl implements BankFileGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/bankFile.properties");

    @Override
    public List<BankFileDto> findAll(Connection conn) {
        String query = QUERIES.getProperty("bankFile.findAll");
        return AppDatabase.executeQueryPojo(BankFileDto.class, query, conn);
    }

    @Override
    public List<BankFileDto> findByBatchId(int batchId, Connection conn) {
        String query = QUERIES.getProperty("bankFile.findByBatchId");
        return AppDatabase.executeQueryPojo(BankFileDto.class, query, conn, batchId);
    }

    @Override
    public Optional<BankFileDto> findByReceiptId(int receiptId, Connection conn) {
        String query = QUERIES.getProperty("bankFile.findByReceiptId");
        List<BankFileDto> dtos = AppDatabase.executeQueryPojo(
                BankFileDto.class, query, conn, receiptId);
        if (dtos.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(dtos.get(0));
    }

    @Override
    public int insert(BankFileDto bankFile, Connection conn) {
        String query = QUERIES.getProperty("bankFile.insert");
        return AppDatabase.executeInsert(query, conn,
                bankFile.batchId(),
                bankFile.receiptId(),
                bankFile.fileName(),
                bankFile.createdAt()
        );
    }
}
