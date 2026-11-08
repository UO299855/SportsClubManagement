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
import ips.clubmanagement.model.service.receipt.SepaConfig;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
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

        Map<Integer, ReceiptDto> receiptsById = new HashMap<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptsById.put(receipt.id(), receipt);
        }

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

            receipts.add(new BatchReceipt(
                    receipt.id(),
                    receipt.memberId(),
                    memberNames.getOrDefault(receipt.memberId(), "Socio desconocido"),
                    ReceiptConcept.format(
                            linesByReceipt.getOrDefault(receipt.id(), List.of()),
                            feesByReceipt.getOrDefault(receipt.id(), List.of()),
                            courseNames),
                    receipt.emissionDate(),
                    receipt.valueDate(),
                    receipt.amount(),
                    ReceiptStatus.valueOf(receipt.status()),
                    fileNameByReceipt.get(receipt.id())
            ));
        }

        receipts.sort(Comparator
                .comparing(BatchReceipt::memberName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(BatchReceipt::id));

        double total = receipts.stream().mapToDouble(BatchReceipt::amount).sum();
        List<String> fileNames = receipts.stream()
                .map(BatchReceipt::fileName)
                .filter(name -> name != null && !name.isBlank())
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .toList();

        Path responseFile = SepaConfig.exportDirectory()
                .resolve(BankResponseFileGenerator.fileName(batchId));
        String bankResponseFileName = Files.exists(responseFile)
                ? responseFile.getFileName().toString()
                : null;

        return new BatchDetails(
                batch.id(),
                batch.createdAt(),
                receipts,
                total,
                fileNames,
                bankResponseFileName);
    }
}
