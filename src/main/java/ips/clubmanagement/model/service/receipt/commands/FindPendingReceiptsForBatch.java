package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchItemDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.PendingReceipt;

import java.sql.Connection;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Obtiene los recibos que todavía pueden incluirse en un lote de cobro.
 */
public class FindPendingReceiptsForBatch implements Command<List<PendingReceipt>> {

    private final Integer memberId;
    private final YearMonth month;
    private final Integer courseId;

    public FindPendingReceiptsForBatch(Integer memberId, YearMonth month, Integer courseId) {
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

        Map<Integer, List<ReceiptCourseDto>> linesByReceipt = new HashMap<>();
        for (ReceiptCourseDto line : Factories.persistence.createReceiptCourseGateway().findAll(conn)) {
            linesByReceipt
                    .computeIfAbsent(line.receiptId(), ignored -> new ArrayList<>())
                    .add(line);
        }

        Map<Integer, List<RetroactiveFeeDto>> feesByReceipt = new HashMap<>();
        for (RetroactiveFeeDto fee : Factories.persistence.createRetroactiveFeeGateway().findAll(conn)) {
            if (fee.receiptId() == null) {
                continue;
            }
            feesByReceipt
                    .computeIfAbsent(fee.receiptId(), ignored -> new ArrayList<>())
                    .add(fee);
        }

        Set<Integer> receiptsInBatches = new HashSet<>();
        for (ReceiptBatchItemDto item : Factories.persistence.createReceiptBatchGateway().findAllItems(conn)) {
            receiptsInBatches.add(item.receiptId());
        }

        List<PendingReceipt> pending = new ArrayList<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            if (!ReceiptStatus.GENERATED.name().equals(receipt.status())) {
                continue;
            }
            if (receiptsInBatches.contains(receipt.id())) {
                continue;
            }
            if (memberId != null && !memberId.equals(receipt.memberId())) {
                continue;
            }
            if (month != null && !month.equals(YearMonth.from(receipt.valueDate()))) {
                continue;
            }

            List<ReceiptCourseDto> lines = linesByReceipt.getOrDefault(receipt.id(), List.of());
            List<RetroactiveFeeDto> fees = feesByReceipt.getOrDefault(receipt.id(), List.of());
            if (courseId != null
                    && lines.stream().noneMatch(line -> courseId.equals(line.courseId()))
                    && fees.stream().noneMatch(fee -> courseId.equals(fee.courseId()))) {
                continue;
            }

            pending.add(new PendingReceipt(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    ReceiptConcept.format(lines, fees, courseNames),
                    receipt.valueDate(),
                    receipt.amount()
            ));
        }

        pending.sort(Comparator
                .comparing(PendingReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(PendingReceipt::valueDate)
                .thenComparing(PendingReceipt::id));

        return pending;
    }
}
