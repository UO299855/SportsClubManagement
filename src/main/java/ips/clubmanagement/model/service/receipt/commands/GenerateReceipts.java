package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class GenerateReceipts implements Command<Integer> {

    private final List<Integer> inscriptionIds;

    public GenerateReceipts(List<Integer> inscriptionIds) {
        this.inscriptionIds = inscriptionIds;
    }

    @Override
    public Integer execute(Connection conn) throws PersistenceException {
        if (inscriptionIds == null || inscriptionIds.isEmpty()) {
            throw new BusinessException("No hay inscripciones seleccionadas.");
        }

        Set<Integer> uniqueIds = new LinkedHashSet<>();
        for (Integer inscriptionId : inscriptionIds) {
            if (inscriptionId == null) {
                throw new BusinessException("Hay una inscripción seleccionada no válida.");
            }
            uniqueIds.add(inscriptionId);
        }

        Map<ReceiptKey, List<InscriptionDto>> groups = new LinkedHashMap<>();
        for (Integer inscriptionId : uniqueIds) {
            InscriptionDto inscription = Factories.persistence.createInscriptionGateway()
                    .findById(inscriptionId, conn)
                    .orElseThrow(() -> new BusinessException(
                            "La inscripción " + inscriptionId + " no existe."));

            ReceiptKey key = new ReceiptKey(inscription.memberId(), inscription.inscriptionMonth());
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(inscription);
        }

        double courseAmount = CoursePrice.value();
        LocalDate emissionDate = LocalDate.now();
        int generated = 0;

        for (Map.Entry<ReceiptKey, List<InscriptionDto>> entry : groups.entrySet()) {
            ReceiptKey key = entry.getKey();
            List<InscriptionDto> inscriptions = entry.getValue();

            if (Factories.persistence.createReceiptGateway()
                    .findByMemberAndValueDate(key.memberId(), key.valueDate(), conn)
                    .isPresent()) {
                throw new BusinessException("Ya existe un recibo para el socio "
                        + key.memberId() + " y el mes " + key.valueDate() + ".");
            }

            double amount = courseAmount * inscriptions.size();
            int receiptId = Factories.persistence.createReceiptGateway().insert(
                    new ReceiptDto(
                            null,
                            key.memberId(),
                            emissionDate,
                            key.valueDate(),
                            amount,
                            ReceiptStatus.GENERATED.name()
                    ),
                    conn
            );

            for (InscriptionDto inscription : inscriptions) {
                Factories.persistence.createReceiptCourseGateway().insert(
                        new ReceiptCourseDto(
                                null,
                                receiptId,
                                inscription.courseId(),
                                courseAmount
                        ),
                        conn
                );
            }

            generated++;
        }

        return generated;
    }

    private record ReceiptKey(Integer memberId, LocalDate valueDate) {
    }
}
