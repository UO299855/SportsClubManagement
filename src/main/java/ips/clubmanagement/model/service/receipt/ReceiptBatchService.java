package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Servicio de consulta de lotes de cobro y de simulación de la respuesta del
 * banco.
 */
public interface ReceiptBatchService {

    record BatchSummary(
            Integer id,
            LocalDateTime createdAt,
            int receiptCount,
            double totalAmount
    ) {}

    record BatchReceipt(
            Integer id,
            Integer memberId,
            String memberName,
            String concept,
            LocalDate emissionDate,
            LocalDate valueDate,
            double amount,
            ReceiptStatus status,
            int claimCount,
            String fileName
    ) {}

    record BankReturn(
            Integer receiptId,
            Integer memberId,
            String memberName,
            String iban,
            double amount,
            String concept,
            LocalDate valueDate,
            LocalDate emissionDate,
            String reasonCode,
            String reason
    ) {}

    record BankResponseDetails(
            int batchId,
            String fileName,
            LocalDate responseDate,
            List<BankReturn> returns
    ) {}

    record BatchDetails(
            Integer id,
            LocalDateTime createdAt,
            List<BatchReceipt> receipts,
            double totalAmount,
            List<String> fileNames,
            String bankResponseFileName
    ) {
        public int receiptCount() {
            return receipts.size();
        }
    }

    List<BatchSummary> findAllBatches();

    BatchDetails findBatch(int batchId);

    /**
     * Simula la respuesta del banco para un lote ya emitido.
     *
     * <p>Los recibos indicados en {@code returns} se marcan como devueltos y el
     * resto como aceptados. El fichero de respuesta solo contiene los recibos
     * devueltos.</p>
     *
     * @param batchId lote sobre el que se simula la respuesta.
     * @param returns motivos de devolución indexados por id de recibo.
     * @return los datos de la respuesta simulada.
     */
    BankResponseDetails simulateBankResponse(int batchId, Map<Integer, ReturnReason> returns);

    /**
     * Comprueba que se puede simular la respuesta del banco para un lote sin
     * generar ningún fichero.
     *
     * @param batchId lote sobre el que se simula la respuesta.
     * @param returns motivos de devolución indexados por id de recibo.
     */
    void validateBankResponse(int batchId, Map<Integer, ReturnReason> returns);

    /**
     * Simula la respuesta del banco para un lote ya emitido y guarda el fichero
     * generado en el directorio indicado.
     *
     * @param batchId lote sobre el que se simula la respuesta.
     * @param returns motivos de devolución indexados por id de recibo.
     * @param exportDirectory directorio donde se guardará el fichero de respuesta.
     * @return los datos de la respuesta simulada.
     */
    BankResponseDetails simulateBankResponse(
            int batchId,
            Map<Integer, ReturnReason> returns,
            Path exportDirectory);

    List<ReceiptBatch> findInTimeInterval(LocalDate start, LocalDate end);
}
