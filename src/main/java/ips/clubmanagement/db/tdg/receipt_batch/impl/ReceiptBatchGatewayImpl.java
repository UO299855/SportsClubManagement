package ips.clubmanagement.db.tdg.receipt_batch.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class ReceiptBatchGatewayImpl implements ReceiptBatchGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/receiptBatch.properties");

    @Override
    public Optional<ReceiptBatchDto> findById(int id, Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.findById");
        List<ReceiptBatchDto> dtos = AppDatabase.executeQueryPojo(
                ReceiptBatchDto.class, query, conn, id);
        if (dtos.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(dtos.get(0));
    }

    @Override
    public List<ReceiptBatchDto> findAll(Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.findAll");
        return AppDatabase.executeQueryPojo(ReceiptBatchDto.class, query, conn);
    }

    @Override
    public int insert(ReceiptBatchDto batch, Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.insert");
        return AppDatabase.executeInsert(query, conn, batch.createdAt());
    }

    @Override
    public List<ReceiptBatchItemDto> findAllItems(Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.findAllItems");
        return AppDatabase.executeQueryPojo(ReceiptBatchItemDto.class, query, conn);
    }

    @Override
    public List<ReceiptBatchItemDto> findItemsByBatchId(int batchId, Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.findItemsByBatchId");
        return AppDatabase.executeQueryPojo(ReceiptBatchItemDto.class, query, conn, batchId);
    }

    @Override
    public Optional<ReceiptBatchItemDto> findItemByReceiptId(int receiptId, Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.findItemByReceiptId");
        List<ReceiptBatchItemDto> dtos = AppDatabase.executeQueryPojo(
                ReceiptBatchItemDto.class, query, conn, receiptId);
        if (dtos.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(dtos.get(0));
    }

    @Override
    public boolean insertItem(ReceiptBatchItemDto item, Connection conn) {
        String query = QUERIES.getProperty("receiptBatch.insertItem");
        int rowsAffected = AppDatabase.executeUpdate(
                query, conn, item.batchId(), item.receiptId());
        return rowsAffected > 0;
    }
}
