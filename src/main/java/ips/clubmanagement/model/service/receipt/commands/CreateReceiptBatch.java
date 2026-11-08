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
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.SepaConfig;
import ips.clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator;
import ips.clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Creditor;
import ips.clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Debtor;
import ips.clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Transaction;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Crea un lote, genera un fichero SEPA por socio y marca los recibos como emitidos.
 */
public class CreateReceiptBatch implements Command<BatchDetails> {

    private final List<Integer> receiptIds;

    public CreateReceiptBatch(List<Integer> receiptIds) {
        this.receiptIds = receiptIds;
    }

    @Override
    public BatchDetails execute(Connection conn) throws PersistenceException {
        Set<Integer> uniqueIds = validateIds();

        Map<Integer, ReceiptDto> receiptsById = new HashMap<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptsById.put(receipt.id(), receipt);
        }

        Map<Integer, ReceiptBatchItemDto> itemsByReceipt = new HashMap<>();
        for (ReceiptBatchItemDto item : Factories.persistence.createReceiptBatchGateway().findAllItems(conn)) {
            itemsByReceipt.put(item.receiptId(), item);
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

        Map<Integer, String> courseNames = new HashMap<>();
        for (CourseSummaryDto course : Factories.persistence.createCourseGateway().findAll(conn)) {
            courseNames.put(course.id(), course.name());
        }

        Map<Integer, MemberDto> membersById = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findAll(conn)) {
            membersById.put(member.id(), member);
        }

        List<ReceiptDto> receipts = new ArrayList<>();
        for (Integer receiptId : uniqueIds) {
            ReceiptDto receipt = receiptsById.get(receiptId);
            if (receipt == null) {
                throw new BusinessException("El recibo " + receiptId + " no existe.");
            }
            if (!ReceiptStatus.GENERATED.name().equals(receipt.status())) {
                throw new BusinessException("El recibo " + receiptId
                        + " no está pendiente de enviar al banco.");
            }
            if (itemsByReceipt.containsKey(receiptId)) {
                throw new BusinessException("El recibo " + receiptId
                        + " ya pertenece a un lote de cobro.");
            }

            MemberDto member = membersById.get(receipt.memberId());
            if (member == null) {
                throw new BusinessException("No existe el socio del recibo " + receiptId + ".");
            }
            if (member.iban() == null || member.iban().isBlank()) {
                throw new BusinessException("El socio " + member.name()
                        + " no tiene IBAN configurado.");
            }

            receipts.add(receipt);
        }

        Creditor creditor = new Creditor(
                SepaConfig.creditorName(),
                SepaConfig.creditorIban(),
                SepaConfig.creditorBic(),
                SepaConfig.creditorIdentifier()
        );

        LocalDateTime createdAt = LocalDateTime.now();
        Path exportDirectory = SepaConfig.exportDirectory();
        List<Path> writtenFiles = new ArrayList<>();

        try {
            int batchId = Factories.persistence.createReceiptBatchGateway().insert(
                    new ReceiptBatchDto(null, createdAt), conn);

            Map<Integer, List<ReceiptDto>> receiptsByMember = new LinkedHashMap<>();
            for (ReceiptDto receipt : receipts) {
                receiptsByMember
                        .computeIfAbsent(receipt.memberId(), ignored -> new ArrayList<>())
                        .add(receipt);
            }

            Map<Integer, String> fileNameByMember = new HashMap<>();
            Files.createDirectories(exportDirectory);

            for (Map.Entry<Integer, List<ReceiptDto>> entry : receiptsByMember.entrySet()) {
                MemberDto member = membersById.get(entry.getKey());
                String fileName = "lote_" + batchId + "_socio_" + member.id() + ".xml";
                List<Transaction> transactions = entry.getValue().stream()
                        .map(receipt -> new Transaction(
                                receipt.id(),
                                receipt.amount(),
                                ReceiptConcept.format(
                                        linesByReceipt.getOrDefault(receipt.id(), List.of()),
                                        feesByReceipt.getOrDefault(receipt.id(), List.of()),
                                        courseNames),
                                receipt.emissionDate(),
                                receipt.valueDate()))
                        .toList();

                String xml = SepaDirectDebitFileGenerator.generate(
                        batchId,
                        createdAt,
                        creditor,
                        new Debtor(member.id(), member.name(), member.nif(), member.iban()),
                        transactions
                );

                Path file = exportDirectory.resolve(fileName);
                writtenFiles.add(file);
                Files.writeString(file, xml, StandardCharsets.UTF_8);
                fileNameByMember.put(member.id(), fileName);
            }

            for (ReceiptDto receipt : receipts) {
                Factories.persistence.createReceiptBatchGateway().insertItem(
                        new ReceiptBatchItemDto(batchId, receipt.id()), conn);

                Factories.persistence.createReceiptGateway().update(
                        new ReceiptDto(
                                receipt.id(),
                                receipt.memberId(),
                                receipt.emissionDate(),
                                receipt.valueDate(),
                                receipt.amount(),
                                ReceiptStatus.ISSUED.name()
                        ),
                        conn
                );

                Factories.persistence.createBankFileGateway().insert(
                        new BankFileDto(
                                null,
                                batchId,
                                receipt.id(),
                                fileNameByMember.get(receipt.memberId()),
                                createdAt
                        ),
                        conn
                );
            }

            return new FindReceiptBatchDetails(batchId).execute(conn);
        } catch (IOException exception) {
            deleteFiles(writtenFiles);
            throw new BusinessException("No se ha podido generar el fichero SEPA: "
                    + exception.getMessage());
        } catch (RuntimeException exception) {
            deleteFiles(writtenFiles);
            throw exception;
        }
    }

    private Set<Integer> validateIds() {
        if (receiptIds == null || receiptIds.isEmpty()) {
            throw new BusinessException("No hay recibos seleccionados.");
        }

        Set<Integer> uniqueIds = new LinkedHashSet<>();
        for (Integer receiptId : receiptIds) {
            if (receiptId == null) {
                throw new BusinessException("Hay un recibo seleccionado no válido.");
            }
            uniqueIds.add(receiptId);
        }
        return uniqueIds;
    }

    private void deleteFiles(List<Path> files) {
        for (Path file : files) {
            try {
                Files.deleteIfExists(file);
            } catch (IOException ignored) {
                // No se puede hacer nada más; el error original es más importante.
            }
        }
    }
}
