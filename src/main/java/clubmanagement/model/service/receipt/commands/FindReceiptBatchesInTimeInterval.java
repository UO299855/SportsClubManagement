package clubmanagement.model.service.receipt.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Receipt;
import clubmanagement.model.entity.ReceiptBatch;
import clubmanagement.model.entity.creation.ReceiptBatchCreator;
import clubmanagement.model.entity.creation.ReceiptCreator;
import clubmanagement.model.service.command.Command;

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
