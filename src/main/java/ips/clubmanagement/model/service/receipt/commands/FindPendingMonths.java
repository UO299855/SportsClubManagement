package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;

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
        List<InscriptionDto> allInscriptions = Factories.persistence
                .createInscriptionGateway().findAllIncludingInactive(conn);
        List<ReceiptDto> receipts = Factories.persistence.createReceiptGateway().findAll(conn);
        List<ReceiptCourseDto> receiptCourses = Factories.persistence
                .createReceiptCourseGateway().findAll(conn);
        List<RetroactiveFeeDto> retroactiveFees = Factories.persistence
                .createRetroactiveFeeGateway().findAll(conn);

        Set<ReceiptKey> receiptKeys = new HashSet<>();
        for (ReceiptDto receipt : receipts) {
            receiptKeys.add(new ReceiptKey(receipt.memberId(), receipt.valueDate()));
        }

        YearMonth currentMonth = YearMonth.now();
        Set<YearMonth> months = new TreeSet<>(Comparator.reverseOrder());

        for (InscriptionDto inscription : allInscriptions) {
            if (!inscription.active()) {
                continue;
            }
            ReceiptKey key = new ReceiptKey(
                    inscription.memberId(),
                    inscription.inscriptionMonth());
            if (!receiptKeys.contains(key)) {
                YearMonth inscriptionMonth = YearMonth.from(inscription.inscriptionMonth());
                if (!inscriptionMonth.isAfter(currentMonth)) {
                    months.add(inscriptionMonth);
                }
            }
        }

        LocalDate upToMonth = currentMonth.atDay(1);
        for (LocalDate retroactiveMonth : RetroactiveFees.pendingMonths(
                allInscriptions, receipts, receiptCourses, retroactiveFees,
                upToMonth, CoursePrice.value())) {
            YearMonth month = YearMonth.from(retroactiveMonth);
            if (!month.isAfter(currentMonth)) {
                months.add(month);
            }
        }

        return new ArrayList<>(months);
    }

    private record ReceiptKey(Integer memberId, LocalDate valueDate) {
    }
}
