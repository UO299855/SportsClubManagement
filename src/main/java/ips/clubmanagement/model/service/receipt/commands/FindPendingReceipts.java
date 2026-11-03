package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FindPendingReceipts implements Command<List<PendingReceipt>> {

    private final Integer memberId;
    private final YearMonth month;
    private final Integer courseId;

    public FindPendingReceipts(Integer memberId, YearMonth month, Integer courseId) {
        this.memberId = memberId;
        this.month = month;
        this.courseId = courseId;
    }

    @Override
    public List<PendingReceipt> execute(Connection conn) throws PersistenceException {
        Map<Integer, String> memberNames = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findAll(conn)) {
            memberNames.put(member.id(), member.name());
        }

        Map<Integer, String> courseNames = new HashMap<>();
        for (CourseSummaryDto course : Factories.persistence.createCourseGateway().findAll(conn)) {
            courseNames.put(course.id(), course.name());
        }

        Set<ReceiptKey> receiptKeys = new HashSet<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptKeys.add(new ReceiptKey(receipt.memberId(), receipt.courseId(), receipt.valueDate()));
        }

        double amount = CoursePrice.value();
        List<PendingReceipt> pending = new ArrayList<>();
        for (InscriptionDto inscription : Factories.persistence.createInscriptionGateway().findAll(conn)) {
            ReceiptKey key = new ReceiptKey(
                    inscription.memberId(),
                    inscription.courseId(),
                    inscription.inscriptionMonth());
            if (receiptKeys.contains(key)) {
                continue;
            }

            if (memberId != null && !memberId.equals(inscription.memberId())) {
                continue;
            }
            if (month != null && !month.equals(YearMonth.from(inscription.inscriptionMonth()))) {
                continue;
            }
            if (courseId != null && !courseId.equals(inscription.courseId())) {
                continue;
            }

            pending.add(new PendingReceipt(
                    inscription.id(),
                    inscription.memberId(),
                    memberNames.getOrDefault(inscription.memberId(), "Socio desconocido"),
                    inscription.courseId(),
                    courseNames.getOrDefault(inscription.courseId(), "Cursillo desconocido"),
                    inscription.inscriptionDate(),
                    amount
            ));
        }

        pending.sort(Comparator
                .comparing(PendingReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PendingReceipt::courseName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PendingReceipt::inscriptionDate));

        return pending;
    }

    private record ReceiptKey(Integer memberId, Integer courseId, LocalDate valueDate) {
    }
}
