package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.creation.ReceiptCreator;
import ips.clubmanagement.model.service.command.Command;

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
        var receipts = receiptGateway.findAll(conn).stream()
                .filter(receipt -> receipt.valueDate().isAfter(start.minusDays(1))
                        && receipt.valueDate().isBefore(end.plusDays(1)))
                .toList();
        for (var receipt : receipts) {
            var courseLines = Factories.persistence.createReceiptCourseGateway().findByReceiptId(receipt.id(), conn);
            result.add(ReceiptCreator.fromDto(receipt, courseLines));
        }
        return result;
    }
}
