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
import ips.clubmanagement.model.service.receipt.ReceiptService.ReturnedReceipt;
import ips.clubmanagement.model.service.receipt.ReissueSurcharge;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Obtiene todos los recibos devueltos, sin aplicar filtros de pantalla, y
 * calcula el recargo y el concepto que tendría su reemisión.
 */
public class FindReturnedReceipts implements Command<List<ReturnedReceipt>> {

    @Override
    public List<ReturnedReceipt> execute(Connection conn) throws PersistenceException {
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

        List<ReceiptDto> allReceipts = Factories.persistence.createReceiptGateway().findAll(conn);
        Map<ChainKey, ReceiptDto> baseByKey = new HashMap<>();
        for (ReceiptDto receipt : allReceipts) {
            if (safeClaimCount(receipt) == 0) {
                baseByKey.put(new ChainKey(receipt.memberId(), receipt.valueDate()), receipt);
            }
        }

        List<ReturnedReceipt> returned = new ArrayList<>();
        for (ReceiptDto receipt : allReceipts) {
            if (!memberNames.containsKey(receipt.memberId())) {
                continue;
            }
            if (!ReceiptStatus.RETURNED.name().equals(receipt.status())) {
                continue;
            }

            ReceiptDto base = baseByKey.get(
                    new ChainKey(receipt.memberId(), receipt.valueDate()));
            if (base == null) {
                throw new BusinessException("No se encuentra el recibo base del socio "
                        + receipt.memberId() + " para la fecha de valor "
                        + receipt.valueDate() + ".");
            }

            double newAmount = ReissueSurcharge.apply(receipt.amount());
            double surcharge = ReissueSurcharge.round(newAmount - receipt.amount());
            String concept = ReceiptConcept.formatIncorriente(
                    linesByReceipt.getOrDefault(base.id(), List.of()),
                    feesByReceipt.getOrDefault(base.id(), List.of()),
                    courseNames,
                    surcharge);

            returned.add(new ReturnedReceipt(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    concept,
                    receipt.valueDate(),
                    receipt.amount(),
                    newAmount,
                    safeClaimCount(receipt) + 1
            ));
        }

        returned.sort(Comparator
                .comparing(ReturnedReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ReturnedReceipt::valueDate)
                .thenComparing(ReturnedReceipt::id));

        return returned;
    }

    private static int safeClaimCount(ReceiptDto receipt) {
        return receipt.claimCount() == null ? 0 : receipt.claimCount();
    }

    private record ChainKey(Integer memberId, LocalDate valueDate) {
    }
}
