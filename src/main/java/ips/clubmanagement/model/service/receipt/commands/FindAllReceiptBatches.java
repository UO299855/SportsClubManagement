package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchItemDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchSummary;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FindAllReceiptBatches implements Command<List<BatchSummary>> {

    @Override
    public List<BatchSummary> execute(Connection conn) throws PersistenceException {
        Map<Integer, ReceiptDto> receiptsById = new HashMap<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptsById.put(receipt.id(), receipt);
        }

        Map<Integer, List<ReceiptBatchItemDto>> itemsByBatch = new HashMap<>();
        for (ReceiptBatchItemDto item : Factories.persistence.createReceiptBatchGateway().findAllItems(conn)) {
            itemsByBatch
                    .computeIfAbsent(item.batchId(), ignored -> new ArrayList<>())
                    .add(item);
        }

        List<BatchSummary> batches = new ArrayList<>();
        for (ReceiptBatchDto batch : Factories.persistence.createReceiptBatchGateway().findAll(conn)) {
            List<ReceiptBatchItemDto> items = itemsByBatch.getOrDefault(batch.id(), List.of());
            double total = items.stream()
                    .map(item -> receiptsById.get(item.receiptId()))
                    .filter(receipt -> receipt != null && receipt.amount() != null)
                    .mapToDouble(ReceiptDto::amount)
                    .sum();

            batches.add(new BatchSummary(
                    batch.id(),
                    batch.createdAt(),
                    items.size(),
                    total
            ));
        }
        return batches;
    }
}
