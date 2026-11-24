package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.bank_file.BankFileGateway.BankFileDto;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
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
import ips.clubmanagement.model.service.receipt.CoursePrice;
import ips.clubmanagement.model.service.receipt.ReceiptService.GenerationResult;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;
import ips.clubmanagement.model.service.receipt.ReissueSurcharge;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Genera los recibos seleccionados, reemite todos los recibos devueltos si se
 * solicita, crea un lote y escribe su fichero SEPA. Todo se hace con la misma
 * conexión y, por tanto, en una única transacción.
 */
public class GenerateAndIssueBatch implements Command<GenerationResult> {

    private final List<PendingReceiptKey> keys;
    private final boolean includeIncorrientes;
    private final Path exportDirectory;

    public GenerateAndIssueBatch(
            List<PendingReceiptKey> keys,
            boolean includeIncorrientes,
            Path exportDirectory) {
        this.keys = keys;
        this.includeIncorrientes = includeIncorrientes;
        this.exportDirectory = exportDirectory;
    }

    @Override
    public GenerationResult execute(Connection conn) throws PersistenceException {
        List<PendingReceiptKey> selectedKeys = normalizeKeys();
        YearMonth currentMonth = YearMonth.now();
        for (PendingReceiptKey key : selectedKeys) {
            if (YearMonth.from(key.valueDate()).isAfter(currentMonth)) {
                throw new BusinessException(
                        "No se pueden generar recibos de meses futuros.");
            }
        }

        List<InscriptionDto> allInscriptions = Factories.persistence
                .createInscriptionGateway().findAllIncludingInactive(conn);
        List<ReceiptDto> allReceipts = new ArrayList<>(
                Factories.persistence.createReceiptGateway().findAll(conn));
        List<ReceiptCourseDto> allReceiptCourses = new ArrayList<>(
                Factories.persistence.createReceiptCourseGateway().findAll(conn));
        List<RetroactiveFeeDto> allRetroactiveFees = new ArrayList<>(
                Factories.persistence.createRetroactiveFeeGateway().findAll(conn));

        Map<Integer, MemberDto> membersById = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findAll(conn)) {
            membersById.put(member.id(), member);
        }

        Map<Integer, String> courseNames = new HashMap<>();
        for (CourseSummaryDto course : Factories.persistence.createCourseGateway().findAll(conn)) {
            courseNames.put(course.id(), course.name());
        }

        Map<Integer, List<ReceiptCourseDto>> linesByReceipt = groupLines(allReceiptCourses);
        Map<Integer, List<RetroactiveFeeDto>> feesByReceipt = groupFees(allRetroactiveFees);
        Map<ChainKey, ReceiptDto> baseByKey = baseReceipts(allReceipts);

        LocalDateTime createdAt = LocalDateTime.now();
        LocalDate emissionDate = createdAt.toLocalDate();
        double courseAmount = CoursePrice.value();

        List<GeneratedReceipt> generated = new ArrayList<>();
        int normalCount = 0;
        int reissueCount = 0;

        for (PendingReceiptKey key : selectedKeys) {
            if (hasReceipt(allReceipts, key)) {
                throw new BusinessException("Ya existe un recibo para el socio "
                        + key.memberId() + " y el mes " + key.valueDate() + ".");
            }

            List<InscriptionDto> normalInscriptions = allInscriptions.stream()
                    .filter(inscription -> inscription.active()
                            && inscription.memberId().equals(key.memberId())
                            && inscription.inscriptionMonth().equals(key.valueDate()))
                    .toList();

            List<RetroactiveFees.Charge> retroactiveCharges = RetroactiveFees.pendingFor(
                    allInscriptions,
                    allReceipts,
                    allReceiptCourses,
                    allRetroactiveFees,
                    key.memberId(),
                    key.valueDate(),
                    courseAmount);

            if (normalInscriptions.isEmpty() && retroactiveCharges.isEmpty()) {
                // Puede ocurrir si una cuota ya se cobró en otra selección
                // anterior del mismo lote. No se crea un recibo vacío.
                continue;
            }

            Map<Integer, Double> amountsByCourse = new LinkedHashMap<>();
            for (InscriptionDto inscription : normalInscriptions) {
                amountsByCourse.merge(
                        inscription.courseId(), courseAmount, Double::sum);
            }
            for (RetroactiveFees.Charge charge : retroactiveCharges) {
                amountsByCourse.merge(charge.courseId(), charge.amount(), Double::sum);
            }

            double total = amountsByCourse.values().stream()
                    .mapToDouble(Double::doubleValue)
                    .sum();

            int receiptId = Factories.persistence.createReceiptGateway().insert(
                    new ReceiptDto(
                            null,
                            key.memberId(),
                            emissionDate,
                            key.valueDate(),
                            total,
                            ReceiptStatus.ISSUED.name(),
                            0
                    ),
                    conn
            );

            List<ReceiptCourseDto> newLines = new ArrayList<>();
            for (Map.Entry<Integer, Double> entry : amountsByCourse.entrySet()) {
                int lineId = Factories.persistence.createReceiptCourseGateway().insert(
                        new ReceiptCourseDto(
                                null,
                                receiptId,
                                entry.getKey(),
                                entry.getValue()
                        ),
                        conn
                );
                ReceiptCourseDto line = new ReceiptCourseDto(
                        lineId, receiptId, entry.getKey(), entry.getValue());
                newLines.add(line);
                allReceiptCourses.add(line);
            }

            List<RetroactiveFeeDto> newFees = new ArrayList<>();
            for (RetroactiveFees.Charge charge : retroactiveCharges) {
                int feeId = Factories.persistence.createRetroactiveFeeGateway().insert(
                        new RetroactiveFeeDto(
                                null,
                                key.memberId(),
                                charge.courseId(),
                                charge.originMonth(),
                                key.valueDate(),
                                charge.amount(),
                                receiptId
                        ),
                        conn
                );
                RetroactiveFeeDto fee = new RetroactiveFeeDto(
                        feeId,
                        key.memberId(),
                        charge.courseId(),
                        charge.originMonth(),
                        key.valueDate(),
                        charge.amount(),
                        receiptId
                );
                newFees.add(fee);
                allRetroactiveFees.add(fee);
            }

            ReceiptDto receipt = new ReceiptDto(
                    receiptId,
                    key.memberId(),
                    emissionDate,
                    key.valueDate(),
                    total,
                    ReceiptStatus.ISSUED.name(),
                    0
            );
            allReceipts.add(receipt);
            linesByReceipt.put(receiptId, newLines);
            feesByReceipt.put(receiptId, newFees);
            generated.add(new GeneratedReceipt(
                    receipt,
                    ReceiptConcept.format(newLines, newFees, courseNames)
            ));
            normalCount++;
        }

        if (includeIncorrientes) {
            List<ReceiptDto> returnedReceipts = allReceipts.stream()
                    .filter(receipt -> ReceiptStatus.RETURNED.name().equals(receipt.status()))
                    .toList();

            for (ReceiptDto original : returnedReceipts) {
                ChainKey chainKey = new ChainKey(
                        original.memberId(), original.valueDate());
                ReceiptDto base = baseByKey.get(chainKey);
                if (base == null) {
                    throw new BusinessException("No se encuentra el recibo base del socio "
                            + original.memberId() + " para la fecha de valor "
                            + original.valueDate() + ".");
                }

                int newClaimCount = safeClaimCount(original) + 1;
                boolean duplicate = allReceipts.stream().anyMatch(receipt ->
                        receipt.memberId().equals(original.memberId())
                                && receipt.valueDate().equals(original.valueDate())
                                && safeClaimCount(receipt) == newClaimCount);
                if (duplicate) {
                    throw new BusinessException("Ya existe la reclamación "
                            + newClaimCount + " del socio " + original.memberId()
                            + " para la fecha de valor " + original.valueDate() + ".");
                }

                double newAmount = ReissueSurcharge.apply(original.amount());
                double surcharge = ReissueSurcharge.round(
                        newAmount - original.amount());

                int reissueId = Factories.persistence.createReceiptGateway().insert(
                        new ReceiptDto(
                                null,
                                original.memberId(),
                                emissionDate,
                                original.valueDate(),
                                newAmount,
                                ReceiptStatus.ISSUED.name(),
                                newClaimCount
                        ),
                        conn
                );

                List<ReceiptCourseDto> copiedLines = new ArrayList<>();
                for (ReceiptCourseDto originalLine : linesByReceipt
                        .getOrDefault(original.id(), List.of())) {
                    int lineId = Factories.persistence.createReceiptCourseGateway().insert(
                            new ReceiptCourseDto(
                                    null,
                                    reissueId,
                                    originalLine.courseId(),
                                    originalLine.amount()
                            ),
                            conn
                    );
                    ReceiptCourseDto line = new ReceiptCourseDto(
                            lineId,
                            reissueId,
                            originalLine.courseId(),
                            originalLine.amount()
                    );
                    copiedLines.add(line);
                    allReceiptCourses.add(line);
                }

                ReceiptDto reissue = new ReceiptDto(
                        reissueId,
                        original.memberId(),
                        emissionDate,
                        original.valueDate(),
                        newAmount,
                        ReceiptStatus.ISSUED.name(),
                        newClaimCount
                );
                allReceipts.remove(original);
                allReceipts.add(reissue);
                linesByReceipt.put(reissueId, copiedLines);

                ReceiptDto claimed = new ReceiptDto(
                        original.id(),
                        original.memberId(),
                        original.emissionDate(),
                        original.valueDate(),
                        original.amount(),
                        ReceiptStatus.RECLAMADO.name(),
                        safeClaimCount(original)
                );
                Factories.persistence.createReceiptGateway().update(claimed, conn);
                allReceipts.add(claimed);

                String concept = ReceiptConcept.formatIncorriente(
                        linesByReceipt.getOrDefault(base.id(), List.of()),
                        feesByReceipt.getOrDefault(base.id(), List.of()),
                        courseNames,
                        surcharge);
                generated.add(new GeneratedReceipt(reissue, concept));
                reissueCount++;
            }
        }

        if (generated.isEmpty()) {
            throw new BusinessException(
                    "No hay recibos seleccionados ni devoluciones que reemitir.");
        }

        for (GeneratedReceipt generatedReceipt : generated) {
            validateMember(generatedReceipt.receipt(), membersById);
        }

        Path destination = validateExportDirectory();
        List<Path> writtenFiles = new ArrayList<>();

        try {
            int batchId = Factories.persistence.createReceiptBatchGateway().insert(
                    new ReceiptBatchDto(null, createdAt), conn);

            String fileName = "lote_" + batchId + ".xml";
            Creditor creditor = new Creditor(
                    SepaConfig.creditorName(),
                    SepaConfig.creditorIban(),
                    SepaConfig.creditorBic(),
                    SepaConfig.creditorIdentifier()
            );

            List<Transaction> transactions = generated.stream()
                    .map(item -> {
                        ReceiptDto receipt = item.receipt();
                        MemberDto member = membersById.get(receipt.memberId());
                        return new Transaction(
                                receipt.id(),
                                receipt.amount(),
                                item.concept(),
                                createdAt.toLocalDate(),
                                receipt.valueDate(),
                                new Debtor(
                                        member.id(),
                                        member.name(),
                                        member.nif(),
                                        member.iban())
                        );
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

            for (GeneratedReceipt item : generated) {
                ReceiptDto receipt = item.receipt();
                Factories.persistence.createReceiptBatchGateway().insertItem(
                        new ReceiptBatchItemDto(batchId, receipt.id()), conn);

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

            double totalAmount = generated.stream()
                    .mapToDouble(item -> item.receipt().amount())
                    .sum();
            return new GenerationResult(
                    batchId,
                    normalCount,
                    reissueCount,
                    totalAmount,
                    List.of(fileName)
            );
        } catch (IOException exception) {
            deleteFiles(writtenFiles);
            throw new BusinessException("No se ha podido generar el fichero SEPA: "
                    + exception.getMessage());
        } catch (RuntimeException exception) {
            deleteFiles(writtenFiles);
            throw exception;
        }
    }

    private List<PendingReceiptKey> normalizeKeys() {
        if (keys == null || keys.isEmpty()) {
            if (includeIncorrientes) {
                return List.of();
            }
            throw new BusinessException("No hay recibos seleccionados.");
        }

        Set<PendingReceiptKey> uniqueKeys = new LinkedHashSet<>();
        for (PendingReceiptKey key : keys) {
            if (key == null || key.memberId() == null || key.valueDate() == null) {
                throw new BusinessException("Hay un recibo seleccionado no válido.");
            }
            uniqueKeys.add(new PendingReceiptKey(
                    key.memberId(), key.valueDate().withDayOfMonth(1)));
        }

        List<PendingReceiptKey> ordered = new ArrayList<>(uniqueKeys);
        ordered.sort(Comparator
                .comparing(PendingReceiptKey::valueDate)
                .thenComparing(PendingReceiptKey::memberId));
        return ordered;
    }

    private boolean hasReceipt(List<ReceiptDto> receipts, PendingReceiptKey key) {
        return receipts.stream().anyMatch(receipt ->
                receipt.memberId().equals(key.memberId())
                        && receipt.valueDate().equals(key.valueDate()));
    }

    private Map<Integer, List<ReceiptCourseDto>> groupLines(List<ReceiptCourseDto> lines) {
        Map<Integer, List<ReceiptCourseDto>> grouped = new HashMap<>();
        for (ReceiptCourseDto line : lines) {
            grouped
                    .computeIfAbsent(line.receiptId(), ignored -> new ArrayList<>())
                    .add(line);
        }
        return grouped;
    }

    private Map<Integer, List<RetroactiveFeeDto>> groupFees(List<RetroactiveFeeDto> fees) {
        Map<Integer, List<RetroactiveFeeDto>> grouped = new HashMap<>();
        for (RetroactiveFeeDto fee : fees) {
            if (fee.receiptId() == null) {
                continue;
            }
            grouped
                    .computeIfAbsent(fee.receiptId(), ignored -> new ArrayList<>())
                    .add(fee);
        }
        return grouped;
    }

    private Map<ChainKey, ReceiptDto> baseReceipts(List<ReceiptDto> receipts) {
        Map<ChainKey, ReceiptDto> bases = new HashMap<>();
        for (ReceiptDto receipt : receipts) {
            if (safeClaimCount(receipt) == 0) {
                bases.put(new ChainKey(receipt.memberId(), receipt.valueDate()), receipt);
            }
        }
        return bases;
    }

    private void validateMember(ReceiptDto receipt, Map<Integer, MemberDto> membersById) {
        MemberDto member = membersById.get(receipt.memberId());
        if (member == null) {
            throw new BusinessException(
                    "No existe el socio del recibo " + receipt.id() + ".");
        }
        if (member.iban() == null || member.iban().isBlank()) {
            throw new BusinessException("El socio " + member.name()
                    + " no tiene IBAN configurado.");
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
                // El error original es más importante.
            }
        }
    }

    private static int safeClaimCount(ReceiptDto receipt) {
        return receipt.claimCount() == null ? 0 : receipt.claimCount();
    }

    private record GeneratedReceipt(ReceiptDto receipt, String concept) {
    }

    private record ChainKey(Integer memberId, LocalDate valueDate) {
    }
}
