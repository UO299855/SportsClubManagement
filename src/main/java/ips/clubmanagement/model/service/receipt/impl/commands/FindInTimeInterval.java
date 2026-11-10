package ips.clubmanagement.model.service.receipt.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class FindInTimeInterval implements Command<List<Receipt>> {
    private final LocalDate end;
    private final LocalDate start;

    private final static ReceiptGateway receiptGateway = Factories.persistence.createReceiptGateway();

    public FindInTimeInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<Receipt> execute(Connection conn) throws PersistenceException, BusinessException {
        return List.of(); // TODO
    }
}
