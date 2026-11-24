package ips.clubmanagement.db.tdg.receipt.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class ReceiptGatewayImpl implements ReceiptGateway {

    private final static Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/receipt.properties");


    @Override
    public Optional<ReceiptDto> findById(int id, Connection conn) {
        String query = QUERIES.getProperty("receipt.findById");
        return AppDatabase.executeQueryPojo(ReceiptGateway.ReceiptDto.class, query, conn,id)
                .stream()
                .findFirst();
    }

    @Override
    public Optional<ReceiptDto> findByMemberAndValueDate(int memberId, LocalDate valueDate, Connection conn) {
        String query = QUERIES.getProperty("receipt.findByMemberAndValueDate");
        List<ReceiptDto> dtos = AppDatabase.executeQueryPojo(
                ReceiptDto.class, query, conn, memberId, valueDate);
        if (dtos.isEmpty()) return Optional.empty();
        return Optional.of(dtos.get(0));
    }

    @Override
    public List<ReceiptDto> findAll(Connection conn) {
        String query = QUERIES.getProperty("receipt.findAll");
        return AppDatabase.executeQueryPojo(ReceiptDto.class, query, conn);
    }

    @Override
    public List<ReceiptDto> findInTimeInterval(LocalDate start, LocalDate end, Connection conn) {
        String query = QUERIES.getProperty("receipt.findInTimeInterval");
        var startTime = start.atStartOfDay();
        var endTime = end.atTime(23,59,59);

        return AppDatabase
                .executeQueryPojo(
                    ReceiptDto.class,
                    query,
                    conn,
                    startTime,
                    endTime
                );
    }

    @Override
    public List<ReceiptDto> findByBatchId(int batchId, Connection conn) {
        String query = QUERIES.getProperty("receipt.findByBatchId");
        return AppDatabase.executeQueryPojo(ReceiptDto.class, query, conn, batchId);
    }

    @Override
    public int insert(ReceiptDto receipt, Connection conn) {
        String query = QUERIES.getProperty("receipt.insert");
        return AppDatabase.executeInsert(query, conn,
                receipt.memberId(),
                receipt.emissionDate(),
                receipt.valueDate(),
                receipt.amount(),
                receipt.status(),
                receipt.claimCount()
        );
    }

    @Override
    public boolean update(ReceiptDto receipt, Connection conn) {
        String query = QUERIES.getProperty("receipt.update");
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                receipt.memberId(),
                receipt.emissionDate(),
                receipt.valueDate(),
                receipt.amount(),
                receipt.status(),
                receipt.claimCount(),
                receipt.id()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) {
        String query = QUERIES.getProperty("receipt.delete");
        int rowsAffected = AppDatabase.executeUpdate(query, conn, id);
        return rowsAffected > 0;
    }
}
