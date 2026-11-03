package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.CoursePrice;

import java.sql.Connection;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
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

        Set<ReceiptKey> receiptKeys = new HashSet<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptKeys.add(new ReceiptKey(receipt.memberId(), receipt.courseId(), receipt.valueDate()));
        }

        double amount = CoursePrice.value();
        LocalDate emissionDate = LocalDate.now();
        int generated = 0;

        for (Integer inscriptionId : uniqueIds) {
            InscriptionDto inscription = Factories.persistence.createInscriptionGateway()
                    .findById(inscriptionId, conn)
                    .orElseThrow(() -> new BusinessException(
                            "La inscripción " + inscriptionId + " no existe."));

            ReceiptKey key = new ReceiptKey(
                    inscription.memberId(),
                    inscription.courseId(),
                    inscription.inscriptionMonth());

            if (receiptKeys.contains(key)) {
                throw new BusinessException("Ya existe un recibo para el socio "
                        + inscription.memberId() + ", el cursillo " + inscription.courseId()
                        + " y el mes " + YearMonth.from(inscription.inscriptionMonth()) + ".");
            }

            ReceiptDto receipt = new ReceiptDto(
                    null,
                    inscription.courseId(),
                    inscription.memberId(),
                    emissionDate,
                    inscription.inscriptionMonth(),
                    amount,
                    ReceiptStatus.GENERATED.name()
            );

            Factories.persistence.createReceiptGateway().insert(receipt, conn);
            receiptKeys.add(key);
            generated++;
        }

        return generated;
    }

    private record ReceiptKey(Integer memberId, Integer courseId, LocalDate valueDate) {
    }
}
