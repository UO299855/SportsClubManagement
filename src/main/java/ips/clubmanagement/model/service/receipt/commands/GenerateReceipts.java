package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GenerateReceipts implements Command<Integer> {

    private final List<PendingReceiptKey> keys;

    public GenerateReceipts(List<PendingReceiptKey> keys) {
        this.keys = keys;
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        List<PendingReceiptKey> selectedKeys = validateKeys();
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

        double courseAmount = CoursePrice.value();
        LocalDate emissionDate = LocalDate.now();
        int generated = 0;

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
                            ReceiptStatus.GENERATED.name()
                    ),
                    conn
            );

            for (Map.Entry<Integer, Double> entry : amountsByCourse.entrySet()) {
                Factories.persistence.createReceiptCourseGateway().insert(
                        new ReceiptCourseDto(
                                null,
                                receiptId,
                                entry.getKey(),
                                entry.getValue()
                        ),
                        conn
                );
                allReceiptCourses.add(new ReceiptCourseDto(
                        null, receiptId, entry.getKey(), entry.getValue()));
            }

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
                allRetroactiveFees.add(new RetroactiveFeeDto(
                        feeId,
                        key.memberId(),
                        charge.courseId(),
                        charge.originMonth(),
                        key.valueDate(),
                        charge.amount(),
                        receiptId
                ));
            }

            allReceipts.add(new ReceiptDto(
                    receiptId,
                    key.memberId(),
                    emissionDate,
                    key.valueDate(),
                    total,
                    ReceiptStatus.GENERATED.name()
            ));
            generated++;
        }

        return generated;
    }

    private List<PendingReceiptKey> validateKeys() {
        if (keys == null || keys.isEmpty()) {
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
}
