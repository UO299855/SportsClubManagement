package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.BankResponseFileGenerator;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankResponseDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankReturn;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchReceipt;
import ips.clubmanagement.model.service.receipt.SepaConfig;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Simula la respuesta del banco para un lote de cobro.
 *
 * <p>Solo se incluyen en el fichero de respuesta los recibos que el banco no
 * ha podido cobrar. El resto de recibos del lote se marcan como aceptados.</p>
 */
public class SimulateBankResponse implements Command<BankResponseDetails> {

    private final int batchId;
    private final Map<Integer, ReturnReason> returns;

    public SimulateBankResponse(int batchId, Map<Integer, ReturnReason> returns) {
        this.batchId = batchId;
        this.returns = returns;
    }

    @Override
    public BankResponseDetails execute(Connection conn) throws PersistenceException {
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

        Path exportDirectory = SepaConfig.exportDirectory();
        Path responseFile = exportDirectory.resolve(BankResponseFileGenerator.fileName(batchId));

        if (Files.exists(responseFile)) {
            throw new BusinessException("Ya se ha simulado la respuesta del banco para el lote "
                    + batchId + ".");
        }

        LocalDate responseDate = LocalDate.now();

        try {
            Files.createDirectories(exportDirectory);
            String xml = BankResponseFileGenerator.generate(batchId, responseDate, returnedReceipts);
            Files.writeString(responseFile, xml, StandardCharsets.UTF_8);

            for (BatchReceipt receipt : details.receipts()) {
                String status = selectedReturns.containsKey(receipt.id())
                        ? ReceiptStatus.RETURNED.name()
                        : ReceiptStatus.ACCEPTED.name();

                Factories.persistence.createReceiptGateway().update(
                        new ReceiptDto(
                                receipt.id(),
                                receipt.memberId(),
                                receipt.emissionDate(),
                                receipt.valueDate(),
                                receipt.amount(),
                                status
                        ),
                        conn
                );
            }

            return new BankResponseDetails(
                    batchId,
                    responseFile.getFileName().toString(),
                    responseDate,
                    List.copyOf(returnedReceipts)
            );
        } catch (IOException exception) {
            deleteFile(responseFile);
            throw new BusinessException("No se ha podido generar la respuesta del banco: "
                    + exception.getMessage());
        } catch (RuntimeException exception) {
            deleteFile(responseFile);
            throw exception;
        }
    }

    private void deleteFile(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // El error original es más importante.
        }
    }
}
