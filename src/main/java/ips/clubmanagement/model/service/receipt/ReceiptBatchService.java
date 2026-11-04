package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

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

    record BatchDetails(
            Integer id,
            LocalDateTime createdAt,
            List<BatchReceipt> receipts,
            double totalAmount,
            List<String> fileNames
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
     * Crea el lote, genera un fichero SEPA por cada socio y marca los recibos como emitidos.
     *
     * @param receiptIds ids de los recibos pendientes seleccionados.
     * @return el lote creado, con los recibos y los nombres de fichero generados.
     */
    BatchDetails createBatch(List<Integer> receiptIds);

    List<BatchSummary> findAllBatches();

    BatchDetails findBatch(int batchId);
}
