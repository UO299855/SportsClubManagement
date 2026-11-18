package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * Servicio de agrupación de recibos pendientes en lotes de cobro.
 */
public interface ReceiptBatchService {

    record PendingReceipt(
            Integer id,
            Integer memberId,
            String memberName,
            String concept,
            LocalDate valueDate,
            double amount
    ) {}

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

    List<MemberOption> findAllMembers();

    List<CourseOption> findAllCourses();

    List<YearMonth> findPendingMonths();

    List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId);

    /**
     * Crea el lote, genera un único fichero SEPA para el lote y marca los recibos
     * como emitidos.
     *
     * @param receiptIds ids de los recibos pendientes seleccionados.
     * @return el lote creado, con los recibos y el nombre del fichero generado.
     */
    BatchDetails createBatch(List<Integer> receiptIds);

    /**
     * Comprueba que los recibos indicados pueden agruparse en un lote de cobro
     * sin generar ningún fichero.
     *
     * @param receiptIds ids de los recibos pendientes seleccionados.
     */
    void validateBatch(List<Integer> receiptIds);

    /**
     * Crea el lote, genera un único fichero SEPA para el lote en el directorio
     * indicado y marca los recibos como emitidos.
     *
     * @param receiptIds ids de los recibos pendientes seleccionados.
     * @param exportDirectory directorio donde se guardará el fichero SEPA.
     * @return el lote creado, con los recibos y el nombre del fichero generado.
     */
    BatchDetails createBatch(List<Integer> receiptIds, Path exportDirectory);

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
