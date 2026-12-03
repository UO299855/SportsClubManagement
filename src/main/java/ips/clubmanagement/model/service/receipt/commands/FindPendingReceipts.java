package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.RetroactiveCharge;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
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

        List<InscriptionDto> allInscriptions = Factories.persistence
                .createInscriptionGateway().findAllIncludingInactive(conn);
        List<ReceiptDto> allReceipts = Factories.persistence.createReceiptGateway().findAll(conn);
        List<ReceiptCourseDto> allReceiptCourses = Factories.persistence
                .createReceiptCourseGateway().findAll(conn);
        List<RetroactiveFeeDto> allRetroactiveFees = Factories.persistence
                .createRetroactiveFeeGateway().findAll(conn);

        Set<ReceiptKey> existingReceipts = new HashSet<>();
        for (ReceiptDto receipt : allReceipts) {
            existingReceipts.add(new ReceiptKey(receipt.memberId(), receipt.valueDate()));
        }

        double courseAmount = CoursePrice.value();
        YearMonth currentMonth = YearMonth.now();
        Map<ReceiptKey, PendingGroup> groups = new LinkedHashMap<>();

        for (InscriptionDto inscription : allInscriptions) {
            if (!inscription.active()) {
                continue;
            }
            ReceiptKey key = new ReceiptKey(inscription.memberId(), inscription.inscriptionMonth());
            if (existingReceipts.contains(key)) {
                continue;
            }
            groups.computeIfAbsent(key, ignored -> new PendingGroup())
                    .inscriptions.add(inscription);
        }

        if (month != null) {
            LocalDate targetMonth = month.atDay(1);
            for (Integer currentMemberId : memberIds(allInscriptions)) {
                List<RetroactiveFees.Charge> charges = RetroactiveFees.pendingFor(
                        allInscriptions, allReceipts, allReceiptCourses, allRetroactiveFees,
                        currentMemberId, targetMonth, courseAmount);
                if (charges.isEmpty()) {
                    continue;
                }
                ReceiptKey key = new ReceiptKey(currentMemberId, targetMonth);
                if (existingReceipts.contains(key)) {
                    continue;
                }
                groups.computeIfAbsent(key, ignored -> new PendingGroup())
                        .retroactiveCharges.addAll(charges);
            }
        } else {
            Map<RetroactiveFees.MemberMonth, List<RetroactiveFees.Charge>> pending =
                    RetroactiveFees.pendingByMemberAndMonth(
                            allInscriptions, allReceipts, allReceiptCourses, allRetroactiveFees,
                            currentMonth.atDay(1), courseAmount);
            for (Map.Entry<RetroactiveFees.MemberMonth, List<RetroactiveFees.Charge>> entry
                    : pending.entrySet()) {
                ReceiptKey key = new ReceiptKey(
                        entry.getKey().memberId(), entry.getKey().month());
                if (existingReceipts.contains(key)) {
                    continue;
                }
                groups.computeIfAbsent(key, ignored -> new PendingGroup())
                        .retroactiveCharges.addAll(entry.getValue());
            }
        }

        List<PendingReceipt> pending = new ArrayList<>();
        for (Map.Entry<ReceiptKey, PendingGroup> entry : groups.entrySet()) {
            ReceiptKey key = entry.getKey();
            if (!memberNames.containsKey(key.memberId())) {
                continue;
            }
            PendingGroup group = entry.getValue();
            YearMonth groupMonth = YearMonth.from(key.valueDate());

            if (groupMonth.isAfter(currentMonth)) {
                continue;
            }
            if (memberId != null && !memberId.equals(key.memberId())) {
                continue;
            }
            if (month != null && !month.equals(groupMonth)) {
                continue;
            }
            if (courseId != null && !group.matchesCourse(courseId)) {
                continue;
            }

            List<CourseOption> courses = group.normalCourses(courseNames);
            List<RetroactiveCharge> retroactiveCharges = group.toRetroactiveCharges(
                    courseNames);

            double amount = courseAmount * group.inscriptions.size()
                    + group.retroactiveCharges.stream()
                    .mapToDouble(RetroactiveFees.Charge::amount)
                    .sum();

            pending.add(new PendingReceipt(
                    key.memberId() + "|" + key.valueDate(),
                    group.inscriptions.stream().map(InscriptionDto::id).toList(),
                    key.memberId(),
                    memberNames.getOrDefault(key.memberId(), "Socio desconocido"),
                    courses,
                    retroactiveCharges,
                    key.valueDate(),
                    amount
            ));
        }

        pending.sort(Comparator
                .comparing(PendingReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PendingReceipt::valueDate)
                .thenComparing(PendingReceipt::memberId));

        return pending;
    }

    private static Set<Integer> memberIds(List<InscriptionDto> inscriptions) {
        Set<Integer> ids = new HashSet<>();
        for (InscriptionDto inscription : inscriptions) {
            ids.add(inscription.memberId());
        }
        return ids;
    }

    private static final class PendingGroup {

        private final List<InscriptionDto> inscriptions = new ArrayList<>();
        private final List<RetroactiveFees.Charge> retroactiveCharges = new ArrayList<>();

        private boolean matchesCourse(Integer courseId) {
            return inscriptions.stream().anyMatch(
                    inscription -> courseId.equals(inscription.courseId()))
                    || retroactiveCharges.stream().anyMatch(
                    charge -> courseId.equals(charge.courseId()));
        }

        private List<CourseOption> normalCourses(Map<Integer, String> courseNames) {
            Map<Integer, CourseOption> byCourse = new LinkedHashMap<>();
            for (InscriptionDto inscription : inscriptions) {
                byCourse.putIfAbsent(inscription.courseId(), new CourseOption(
                        inscription.courseId(),
                        courseNames.getOrDefault(
                                inscription.courseId(), "Cursillo desconocido")));
            }
            return byCourse.values().stream()
                    .sorted(Comparator.comparing(
                            CourseOption::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        }

        private List<RetroactiveCharge> toRetroactiveCharges(
                Map<Integer, String> courseNames) {
            return retroactiveCharges.stream()
                    .map(charge -> new RetroactiveCharge(
                            charge.courseId(),
                            courseNames.getOrDefault(
                                    charge.courseId(), "Cursillo desconocido"),
                            charge.originMonth(),
                            charge.amount()))
                    .sorted(Comparator
                            .comparing(RetroactiveCharge::courseName,
                                    String.CASE_INSENSITIVE_ORDER)
                            .thenComparing(RetroactiveCharge::originMonth))
                    .toList();
        }
    }

    private record ReceiptKey(Integer memberId, LocalDate valueDate) {
    }
}
