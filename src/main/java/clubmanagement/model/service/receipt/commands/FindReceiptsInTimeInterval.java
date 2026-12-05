package clubmanagement.model.service.receipt.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.receipt.ReceiptGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Receipt;
import clubmanagement.model.entity.creation.ReceiptCreator;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FindReceiptsInTimeInterval implements Command<List<Receipt>> {
    private final LocalDate end;
    private final LocalDate start;

    private final static ReceiptGateway receiptGateway = Factories.persistence.createReceiptGateway();

    public FindReceiptsInTimeInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<Receipt> execute(Connection conn) throws PersistenceException, BusinessException {
        List<Receipt> result = new ArrayList<>();
        var receipts = receiptGateway.findInTimeInterval(start, end, conn);
        for (var receipt : receipts) {
            var courseLines = Factories.persistence.createReceiptCourseGateway().findByReceiptId(receipt.id(), conn);
            result.add(ReceiptCreator.fromDto(receipt, courseLines));
        }
        return result;
    }
}
