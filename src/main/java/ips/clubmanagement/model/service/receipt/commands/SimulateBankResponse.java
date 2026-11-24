package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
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
    private final Path exportDirectory;

    public SimulateBankResponse(int batchId, Map<Integer, ReturnReason> returns) {
        this(batchId, returns, SepaConfig.exportDirectory());
    }

    public SimulateBankResponse(
            int batchId,
            Map<Integer, ReturnReason> returns,
            Path exportDirectory) {
        this.batchId = batchId;
        this.returns = returns;
        this.exportDirectory = exportDirectory;
    }

    @Override
    public BankResponseDetails execute(Connection conn) throws PersistenceException {
        BankResponseValidator.ValidatedResponse validated =
                BankResponseValidator.validate(conn, batchId, returns);
        BatchDetails details = validated.details();
        Map<Integer, ReturnReason> selectedReturns = validated.selectedReturns();
        List<BankReturn> returnedReceipts = validated.returnedReceipts();

        Path destination = validateExportDirectory();
        Path responseFile = destination.resolve(BankResponseFileGenerator.fileName(batchId));

        LocalDate responseDate = LocalDate.now();

        try {
            Files.createDirectories(destination);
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
                                status,
                                receipt.claimCount()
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

    private Path validateExportDirectory() {
        if (exportDirectory == null) {
            throw new BusinessException(
                    "No se ha indicado dónde guardar la respuesta del banco.");
        }
        return exportDirectory;
    }

    private void deleteFile(Path file) {
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // El error original es más importante.
        }
    }
}
