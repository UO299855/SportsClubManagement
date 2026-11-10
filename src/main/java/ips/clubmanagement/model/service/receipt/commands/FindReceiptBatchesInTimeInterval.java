package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.creation.ReceiptBatchCreator;
import ips.clubmanagement.model.entity.creation.ReceiptCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FindReceiptBatchesInTimeInterval implements Command<List<ReceiptBatch>> {

    private final LocalDate end;
    private final LocalDate start;

    private final static ReceiptBatchGateway batchGateway = Factories.persistence.createReceiptBatchGateway();

    public FindReceiptBatchesInTimeInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }


    @Override
    public List<ReceiptBatch> execute(Connection conn) throws PersistenceException, BusinessException {
        List<ReceiptBatch> result = new ArrayList<>();
        var batches = batchGateway.findAll(conn).stream()
                .filter(batch -> batch.createdAt().toLocalDate().isAfter(start.minusDays(1))
                        && batch.createdAt().toLocalDate().isBefore(end.plusDays(1)))
                .toList();
        for (var batch : batches) {
            List<Receipt> receipts = new ArrayList<>();
            for (var receipt : Factories.persistence.createReceiptGateway()
                    .findByBatchId(batch.id(), conn)) {
                var courseLines = Factories.persistence.createReceiptCourseGateway()
                        .findByReceiptId(receipt.id(), conn);
                receipts.add(ReceiptCreator.fromDto(receipt, courseLines));
            }
            result.add(ReceiptBatchCreator.fromDto(batch, receipts));
        }
        return result;
    }
}
