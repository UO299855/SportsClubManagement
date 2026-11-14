package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchItemDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Validaciones comunes para agrupar recibos pendientes en un lote de cobro.
 */
final class ReceiptBatchValidator {

    record ValidatedSelection(
            List<ReceiptDto> receipts,
            Map<Integer, MemberDto> membersById
    ) {}

    private ReceiptBatchValidator() {
    }

    static ValidatedSelection validate(Connection conn, List<Integer> receiptIds)
            throws PersistenceException {
        Set<Integer> uniqueIds = validateIds(receiptIds);

        Map<Integer, ReceiptDto> receiptsById = new HashMap<>();
        for (ReceiptDto receipt : Factories.persistence.createReceiptGateway().findAll(conn)) {
            receiptsById.put(receipt.id(), receipt);
        }

        Map<Integer, ReceiptBatchItemDto> itemsByReceipt = new HashMap<>();
        for (ReceiptBatchItemDto item : Factories.persistence.createReceiptBatchGateway()
                .findAllItems(conn)) {
            itemsByReceipt.put(item.receiptId(), item);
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

        return new ValidatedSelection(receipts, membersById);
    }

    private static Set<Integer> validateIds(List<Integer> receiptIds) {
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
}
