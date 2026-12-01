package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReceiptView;

import java.sql.Connection;
import java.time.LocalDate;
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

        List<ReceiptDto> allReceipts = Factories.persistence.createReceiptGateway().findAll(conn);
        Map<BaseKey, ReceiptDto> baseByKey = new HashMap<>();
        Map<ClaimKey, ReceiptDto> receiptByClaim = new HashMap<>();
        for (ReceiptDto receipt : allReceipts) {
            int claimCount = safeClaimCount(receipt);
            receiptByClaim.put(
                    new ClaimKey(receipt.memberId(), receipt.valueDate(), claimCount),
                    receipt);
            if (claimCount == 0) {
                baseByKey.put(new BaseKey(receipt.memberId(), receipt.valueDate()), receipt);
            }
        }

        List<ReceiptView> receipts = new ArrayList<>();
        for (ReceiptDto receipt : allReceipts) {
            if (!memberNames.containsKey(receipt.memberId())) {
                continue;
            }
            if (memberId != null && !memberId.equals(receipt.memberId())) {
                continue;
            }
            if (month != null && !month.equals(YearMonth.from(receipt.valueDate()))) {
                continue;
            }
            if (status != null && !status.name().equals(receipt.status())) {
                continue;
            }

            int claimCount = safeClaimCount(receipt);
            ReceiptDto base = claimCount == 0
                    ? receipt
                    : baseByKey.get(new BaseKey(receipt.memberId(), receipt.valueDate()));
            if (base == null) {
                throw new BusinessException("No se encuentra el recibo base del socio "
                        + receipt.memberId() + " para la fecha de valor "
                        + receipt.valueDate() + ".");
            }

            List<ReceiptCourseDto> lines = linesByReceipt.getOrDefault(base.id(), List.of());
            List<RetroactiveFeeDto> fees = feesByReceipt.getOrDefault(base.id(), List.of());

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

            double surcharge = 0;
            if (claimCount > 0) {
                ReceiptDto previous = receiptByClaim.get(new ClaimKey(
                        receipt.memberId(), receipt.valueDate(), claimCount - 1));
                if (previous == null) {
                    throw new BusinessException("No se encuentra la reclamación anterior del socio "
                            + receipt.memberId() + " para la fecha de valor "
                            + receipt.valueDate() + ".");
                }
                surcharge = receipt.amount() - previous.amount();
            }

            String concept = claimCount == 0
                    ? ReceiptConcept.format(lines, fees, courseNames)
                    : ReceiptConcept.formatIncorriente(
                            lines,
                            fees,
                            courseNames,
                            surcharge);

            receipts.add(new ReceiptView(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    new ArrayList<>(receiptCourseIds),
                    concept,
                    receipt.emissionDate(),
                    receipt.valueDate(),
                    receipt.amount(),
                    ReceiptStatus.valueOf(receipt.status()),
                    claimCount
            ));
        }

        receipts.sort(Comparator
                .comparing(ReceiptView::valueDate, Comparator.reverseOrder())
                .thenComparing(ReceiptView::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparingInt(ReceiptView::claimCount)
                .thenComparing(ReceiptView::id));

        return receipts;
    }

    private static int safeClaimCount(ReceiptDto receipt) {
        return receipt.claimCount() == null ? 0 : receipt.claimCount();
    }

    private record BaseKey(Integer memberId, LocalDate valueDate) {
    }

    private record ClaimKey(Integer memberId, LocalDate valueDate, int claimCount) {
    }
}
