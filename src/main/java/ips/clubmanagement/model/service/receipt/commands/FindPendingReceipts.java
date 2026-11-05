package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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

        Map<ReceiptKey, ReceiptDto> existingReceipts = new HashMap<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            existingReceipts.put(new ReceiptKey(receipt.memberId(), receipt.valueDate()), receipt);
        }

        Map<ReceiptKey, List<InscriptionDto>> groups = new LinkedHashMap<>();
        for (InscriptionDto inscription : Factories.persistence.createInscriptionGateway().findAll(conn)) {
            ReceiptKey key = new ReceiptKey(inscription.memberId(), inscription.inscriptionMonth());
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(inscription);
        }

        double courseAmount = CoursePrice.value();
        List<PendingReceipt> pending = new ArrayList<>();
        for (Map.Entry<ReceiptKey, List<InscriptionDto>> entry : groups.entrySet()) {
            ReceiptKey key = entry.getKey();
            List<InscriptionDto> inscriptions = entry.getValue();

            if (existingReceipts.containsKey(key)) {
                continue;
            }
            if (memberId != null && !memberId.equals(key.memberId())) {
                continue;
            }
            if (month != null && !month.equals(YearMonth.from(key.valueDate()))) {
                continue;
            }
            if (courseId != null && inscriptions.stream().noneMatch(
                    inscription -> courseId.equals(inscription.courseId()))) {
                continue;
            }

            List<CourseOption> courses = inscriptions.stream()
                    .map(inscription -> new CourseOption(
                            inscription.courseId(),
                            courseNames.getOrDefault(inscription.courseId(), "Cursillo desconocido")))
                    .sorted(Comparator.comparing(CourseOption::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();

            List<Integer> inscriptionIds = inscriptions.stream()
                    .map(InscriptionDto::id)
                    .toList();

            pending.add(new PendingReceipt(
                    key.memberId() + "|" + key.valueDate(),
                    inscriptionIds,
                    key.memberId(),
                    memberNames.getOrDefault(key.memberId(), "Socio desconocido"),
                    courses,
                    key.valueDate(),
                    courseAmount * inscriptions.size()
            ));
        }

        pending.sort(Comparator
                .comparing(PendingReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PendingReceipt::valueDate)
                .thenComparing(PendingReceipt::memberId));

        return pending;
    }

    private record ReceiptKey(Integer memberId, LocalDate valueDate) {
    }
}
