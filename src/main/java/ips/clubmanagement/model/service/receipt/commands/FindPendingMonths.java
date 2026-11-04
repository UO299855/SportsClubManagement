package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class FindPendingMonths implements Command<List<YearMonth>> {

    @Override
    public List<YearMonth> execute(Connection conn) throws PersistenceException {
        List<InscriptionDto> inscriptions = Factories.persistence.createInscriptionGateway().findAll(conn);
        List<ReceiptDto> receipts = Factories.persistence.createReceiptGateway().findAll(conn);

        Set<ReceiptKey> receiptKeys = new HashSet<>();
        for (ReceiptDto receipt : receipts) {
            receiptKeys.add(new ReceiptKey(receipt.memberId(), receipt.courseId(), receipt.valueDate()));
        }

        Set<YearMonth> months = new TreeSet<>(Comparator.reverseOrder());
        for (InscriptionDto inscription : inscriptions) {
            ReceiptKey key = new ReceiptKey(
                    inscription.memberId(),
                    inscription.courseId(),
                    inscription.inscriptionMonth());
            if (!receiptKeys.contains(key)) {
                months.add(YearMonth.from(inscription.inscriptionMonth()));
            }
        }
        return new ArrayList<>(months);
    }

    private record ReceiptKey(Integer memberId, Integer courseId, LocalDate valueDate) {
    }
}
