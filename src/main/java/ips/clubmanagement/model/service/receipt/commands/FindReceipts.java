package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReceiptView;

import java.sql.Connection;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class FindReceipts implements Command<List<ReceiptView>> {

    private final Integer memberId;
    private final YearMonth month;
    private final Integer courseId;
    private final ReceiptStatus status;

    public FindReceipts(Integer memberId, YearMonth month, Integer courseId, ReceiptStatus status) {
        this.memberId = memberId;
        this.month = month;
        this.courseId = courseId;
        this.status = status;
    }

    @Override
    public List<ReceiptView> execute(Connection conn) throws PersistenceException {
        Map<Integer, String> memberNames = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findAll(conn)) {
            memberNames.put(member.id(), member.name());
        }

        Map<Integer, String> courseNames = new HashMap<>();
        for (CourseSummaryDto course : Factories.persistence.createCourseGateway().findAll(conn)) {
            courseNames.put(course.id(), course.name());
        }

        Map<Integer, List<ReceiptCourseDto>> linesByReceipt = new HashMap<>();
        for (ReceiptCourseDto line : Factories.persistence.createReceiptCourseGateway().findAll(conn)) {
            linesByReceipt
                    .computeIfAbsent(line.receiptId(), key -> new ArrayList<>())
                    .add(line);
        }

        Map<Integer, List<RetroactiveFeeDto>> feesByReceipt = new HashMap<>();
        for (RetroactiveFeeDto fee : Factories.persistence.createRetroactiveFeeGateway().findAll(conn)) {
            if (fee.receiptId() == null) {
                continue;
            }
            feesByReceipt
                    .computeIfAbsent(fee.receiptId(), key -> new ArrayList<>())
                    .add(fee);
        }

        List<ReceiptView> receipts = new ArrayList<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            if (memberId != null && !memberId.equals(receipt.memberId())) {
                continue;
            }
            if (month != null && !month.equals(YearMonth.from(receipt.valueDate()))) {
                continue;
            }
            if (status != null && !status.name().equals(receipt.status())) {
                continue;
            }

            List<ReceiptCourseDto> lines = linesByReceipt.getOrDefault(receipt.id(), List.of());
            List<RetroactiveFeeDto> fees = feesByReceipt.getOrDefault(receipt.id(), List.of());

            Set<Integer> receiptCourseIds = new LinkedHashSet<>();
            for (ReceiptCourseDto line : lines) {
                receiptCourseIds.add(line.courseId());
            }
            for (RetroactiveFeeDto fee : fees) {
                receiptCourseIds.add(fee.courseId());
            }

            if (courseId != null && !receiptCourseIds.contains(courseId)) {
                continue;
            }

            receipts.add(new ReceiptView(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    new ArrayList<>(receiptCourseIds),
                    ReceiptConcept.format(lines, fees, courseNames),
                    receipt.emissionDate(),
                    receipt.valueDate(),
                    receipt.amount(),
                    ReceiptStatus.valueOf(receipt.status())
            ));
        }

        receipts.sort(Comparator
                .comparing(ReceiptView::valueDate)
                .thenComparing(ReceiptView::id)
                .reversed());

        return receipts;
    }
}
