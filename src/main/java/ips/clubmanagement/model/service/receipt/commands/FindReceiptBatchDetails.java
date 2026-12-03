package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.bank_file.BankFileGateway.BankFileDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchItemDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.BankResponseFileGenerator;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchReceipt;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FindReceiptBatchDetails implements Command<BatchDetails> {

    private final int batchId;

    public FindReceiptBatchDetails(int batchId) {
        this.batchId = batchId;
    }

    @Override
    public BatchDetails execute(Connection conn) throws PersistenceException {
        ReceiptBatchDto batch = Factories.persistence.createReceiptBatchGateway()
                .findById(batchId, conn)
                .orElseThrow(() -> new BusinessException(
                        "El lote de cobro " + batchId + " no existe."));

        List<ReceiptDto> allReceipts = Factories.persistence.createReceiptGateway().findAll(conn);
        Map<Integer, ReceiptDto> receiptsById = new HashMap<>();
        Map<BaseKey, ReceiptDto> baseByKey = new HashMap<>();
        Map<ClaimKey, ReceiptDto> receiptByClaim = new HashMap<>();
        for (ReceiptDto receipt : allReceipts) {
            int claimCount = safeClaimCount(receipt);
            receiptsById.put(receipt.id(), receipt);
            receiptByClaim.put(
                    new ClaimKey(receipt.memberId(), receipt.valueDate(), claimCount),
                    receipt);
            if (claimCount == 0) {
                baseByKey.put(new BaseKey(receipt.memberId(), receipt.valueDate()), receipt);
            }
        }

        Map<Integer, String> memberNames = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findByIds(
                allReceipts.stream().map(ReceiptDto::memberId).distinct().toList(), conn)) {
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

        Map<Integer, String> fileNameByReceipt = new HashMap<>();
        for (BankFileDto bankFile : Factories.persistence.createBankFileGateway().findByBatchId(batchId, conn)) {
            fileNameByReceipt.put(bankFile.receiptId(), bankFile.fileName());
        }

        List<BatchReceipt> receipts = new ArrayList<>();
        for (ReceiptBatchItemDto item : Factories.persistence.createReceiptBatchGateway()
                .findItemsByBatchId(batchId, conn)) {
            ReceiptDto receipt = receiptsById.get(item.receiptId());
            if (receipt == null) {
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

            receipts.add(new BatchReceipt(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    concept,
                    receipt.emissionDate(),
                    receipt.valueDate(),
                    receipt.amount(),
                    ReceiptStatus.valueOf(receipt.status()),
                    claimCount,
                    fileNameByReceipt.get(receipt.id())
            ));
        }

        receipts.sort(Comparator
                .comparing(BatchReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BatchReceipt::valueDate)
                .thenComparingInt(BatchReceipt::claimCount)
                .thenComparing(BatchReceipt::id));

        double total = receipts.stream().mapToDouble(BatchReceipt::amount).sum();
        List<String> fileNames = receipts.stream()
                .map(BatchReceipt::fileName)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        boolean responseSimulated = !receipts.isEmpty() && receipts.stream()
                .allMatch(receipt -> receipt.status() == ReceiptStatus.ACCEPTED
                        || receipt.status() == ReceiptStatus.RETURNED
                        || receipt.status() == ReceiptStatus.RECLAMADO);
        String bankResponseFileName = responseSimulated
                ? BankResponseFileGenerator.fileName(batchId)
                : null;

        return new BatchDetails(
                batch.id(),
                batch.createdAt(),
                receipts,
                total,
                fileNames,
                bankResponseFileName);
    }

    private static int safeClaimCount(ReceiptDto receipt) {
        return receipt.claimCount() == null ? 0 : receipt.claimCount();
    }

    private record BaseKey(Integer memberId, LocalDate valueDate) {
    }

    private record ClaimKey(Integer memberId, LocalDate valueDate, int claimCount) {
    }
}
