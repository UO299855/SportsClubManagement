package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankReturn;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchReceipt;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Validaciones comunes para simular la respuesta del banco de un lote.
 */
final class BankResponseValidator {

    record ValidatedResponse(
            BatchDetails details,
            Map<Integer, ReturnReason> selectedReturns,
            List<BankReturn> returnedReceipts
    ) {}

    private BankResponseValidator() {
    }

    static ValidatedResponse validate(
            Connection conn,
            int batchId,
            Map<Integer, ReturnReason> returns) throws PersistenceException {

        BatchDetails details = new FindReceiptBatchDetails(batchId).execute(conn);

        for (BatchReceipt receipt : details.receipts()) {
            if (receipt.status() != ReceiptStatus.ISSUED) {
                throw new BusinessException("El lote " + batchId
                        + " contiene recibos que no están emitidos.");
            }
        }

        Map<Integer, BatchReceipt> receiptsById = new HashMap<>();
        for (BatchReceipt receipt : details.receipts()) {
            receiptsById.put(receipt.id(), receipt);
        }

        Map<Integer, MemberDto> membersById = new HashMap<>();
        for (MemberDto member : Factories.persistence.createMemberGateway().findAll(conn)) {
            membersById.put(member.id(), member);
        }

        Map<Integer, ReturnReason> selectedReturns = returns == null ? Map.of() : returns;

        List<BankReturn> returnedReceipts = new ArrayList<>();
        for (Map.Entry<Integer, ReturnReason> entry : selectedReturns.entrySet()) {
            Integer receiptId = entry.getKey();
            BatchReceipt receipt = receiptsById.get(receiptId);
            if (receipt == null) {
                throw new BusinessException("El recibo " + receiptId
                        + " no pertenece al lote " + batchId + ".");
            }

            ReturnReason reason = entry.getValue();
            if (reason == null) {
                throw new BusinessException("No se ha indicado el motivo de devolución del recibo "
                        + receiptId + ".");
            }

            MemberDto member = membersById.get(receipt.memberId());
            if (member == null) {
                throw new BusinessException("No existe el socio del recibo " + receiptId + ".");
            }

            returnedReceipts.add(new BankReturn(
                    receipt.id(),
                    receipt.memberId(),
                    receipt.memberName(),
                    member.iban(),
                    receipt.amount(),
                    receipt.concept(),
                    receipt.valueDate(),
                    details.createdAt().toLocalDate(),
                    reason.code(),
                    reason.description()
            ));
        }

        return new ValidatedResponse(details, selectedReturns, returnedReceipts);
    }
}
