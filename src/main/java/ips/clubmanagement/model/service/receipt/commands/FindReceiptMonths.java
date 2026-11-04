package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class FindReceiptMonths implements Command<List<YearMonth>> {

    @Override
    public List<YearMonth> execute(Connection conn) throws PersistenceException {
        Set<YearMonth> months = new TreeSet<>(Comparator.reverseOrder());
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            months.add(YearMonth.from(receipt.valueDate()));
        }
        return new ArrayList<>(months);
    }
}
