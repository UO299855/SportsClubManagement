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
import java.util.List;
import java.util.Map;

/**
 * Crea un lote, genera un único fichero SEPA para el lote y marca los recibos
 * como emitidos. La fecha de emisión de cada recibo pasa a ser la fecha de
 * creación del lote.
 */
public class CreateReceiptBatch implements Command<BatchDetails> {

    private final List<Integer> receiptIds;
    private final Path exportDirectory;

    public CreateReceiptBatch(List<Integer> receiptIds) {
        this(receiptIds, SepaConfig.exportDirectory());
    }

    public CreateReceiptBatch(List<Integer> receiptIds, Path exportDirectory) {
        this.receiptIds = receiptIds;
        this.exportDirectory = exportDirectory;
    }

    @Override
    public BatchDetails execute(Connection conn) throws PersistenceException {
        ReceiptBatchValidator.ValidatedSelection selection =
                ReceiptBatchValidator.validate(conn, receiptIds);
        List<ReceiptDto> receipts = selection.receipts();
        Map<Integer, MemberDto> membersById = selection.membersById();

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

        Creditor creditor = new Creditor(
                SepaConfig.creditorName(),
                SepaConfig.creditorIban(),
                SepaConfig.creditorBic(),
                SepaConfig.creditorIdentifier()
        );

        LocalDateTime createdAt = LocalDateTime.now();
        Path destination = validateExportDirectory();
        List<Path> writtenFiles = new ArrayList<>();

        try {
            int batchId = Factories.persistence.createReceiptBatchGateway().insert(
                    new ReceiptBatchDto(null, createdAt), conn);

            String fileName = "lote_" + batchId + ".xml";
            List<Transaction> transactions = receipts.stream()
                    .map(receipt -> {
                        MemberDto member = membersById.get(receipt.memberId());
                        return new Transaction(
                                receipt.id(),
                                receipt.amount(),
                                ReceiptConcept.format(
                                        linesByReceipt.getOrDefault(receipt.id(), List.of()),
                                        feesByReceipt.getOrDefault(receipt.id(), List.of()),
                                        courseNames),
                                createdAt.toLocalDate(),
                                receipt.valueDate(),
                                new Debtor(member.id(), member.name(), member.nif(), member.iban()));
                    })
                    .toList();

            String xml = SepaDirectDebitFileGenerator.generate(
                    batchId,
                    createdAt,
                    creditor,
                    transactions
            );

            Files.createDirectories(destination);
            Path file = destination.resolve(fileName);
            writtenFiles.add(file);
            Files.writeString(file, xml, StandardCharsets.UTF_8);

            for (ReceiptDto receipt : receipts) {
                Factories.persistence.createReceiptBatchGateway().insertItem(
                        new ReceiptBatchItemDto(batchId, receipt.id()), conn);

                Factories.persistence.createReceiptGateway().update(
                        new ReceiptDto(
                                receipt.id(),
                                receipt.memberId(),
                                createdAt.toLocalDate(),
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
                                fileName,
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

    private Path validateExportDirectory() {
        if (exportDirectory == null) {
            throw new BusinessException("No se ha indicado dónde guardar el fichero SEPA.");
        }
        return exportDirectory;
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
