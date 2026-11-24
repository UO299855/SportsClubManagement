package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptBatch;
import ips.clubmanagement.model.entity.ReceiptStatus;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public interface ReceiptService {

    record MemberOption(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record CourseOption(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record PendingReceiptKey(Integer memberId, LocalDate valueDate) {
    }

    record RetroactiveCharge(
            Integer courseId,
            String courseName,
            LocalDate originMonth,
            double amount
    ) {
    }

    /**
     * Conjunto de conceptos de un mismo socio y mes que todavía no tienen recibo.
     * El recibo resultante incluirá todos los cursillos del grupo, tanto los
     * normales como las cuotas retroactivas de meses anteriores.
     */
    record PendingReceipt(
            String key,
            List<Integer> inscriptionIds,
            Integer memberId,
            String memberName,
            List<CourseOption> courses,
            List<RetroactiveCharge> retroactiveCharges,
            LocalDate valueDate,
            double amount
    ) {
        private static final DateTimeFormatter MONTH_FORMAT =
                DateTimeFormatter.ofPattern("MM/yyyy");

        public String concept() {
            List<String> lines = new ArrayList<>();
            for (CourseOption course : courses) {
                lines.add(course.name());
            }
            for (RetroactiveCharge charge : retroactiveCharges) {
                lines.add(charge.courseName() + " (cuota retroactiva "
                        + charge.originMonth().format(MONTH_FORMAT) + ")");
            }
            lines.sort(String.CASE_INSENSITIVE_ORDER);
            return lines.isEmpty() ? "Cuota mensual" : String.join("\n", lines);
        }

        public Integer inscriptionId() {
            return inscriptionIds.isEmpty() ? null : inscriptionIds.get(0);
        }

        public Integer courseId() {
            if (!courses.isEmpty()) {
                return courses.get(0).id();
            }
            return retroactiveCharges.isEmpty() ? null : retroactiveCharges.get(0).courseId();
        }

        public String courseName() {
            return concept();
        }

        public LocalDate inscriptionDate() {
            return valueDate;
        }
    }

    /**
     * Recibo devuelto por el banco y que, por tanto, debe reemitirse.
     *
     * @param currentAmount importe actual del recibo devuelto.
     * @param newAmount     importe que tendrá la reemisión, con el recargo aplicado.
     * @param claimCount    número de reclamación que tendrá la reemisión.
     */
    record ReturnedReceipt(
            Integer id,
            Integer memberId,
            String memberName,
            String concept,
            LocalDate valueDate,
            double currentAmount,
            double newAmount,
            int claimCount
    ) {
        public double surcharge() {
            return ReissueSurcharge.round(newAmount - currentAmount);
        }
    }

    /**
     * Resultado de generar recibos y su lote SEPA en una única transacción.
     *
     * @param normalCount      recibos normales creados.
     * @param incorrienteCount reemisiones de recibos devueltos creadas.
     */
    record GenerationResult(
            Integer batchId,
            int normalCount,
            int incorrienteCount,
            double totalAmount,
            List<String> fileNames
    ) {
        public int totalCount() {
            return normalCount + incorrienteCount;
        }
    }

    record ReceiptView(
            Integer id,
            Integer memberId,
            String memberName,
            List<Integer> courseIds,
            String concept,
            LocalDate emissionDate,
            LocalDate valueDate,
            double amount,
            ReceiptStatus status,
            int claimCount
    ) {
        public Integer courseId() {
            return courseIds.isEmpty() ? null : courseIds.get(0);
        }

        public String courseName() {
            return concept;
        }

        public boolean isIncorriente() {
            return claimCount > 0;
        }
    }

    List<MemberOption> findAllMembers();

    List<CourseOption> findAllCourses();

    List<YearMonth> findPendingMonths();

    List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId);

    /**
     * Busca todos los recibos devueltos por el banco, sin aplicar filtros de
     * pantalla, y calcula cómo quedaría su reemisión.
     */
    List<ReturnedReceipt> findReturnedReceipts();

    /**
     * Genera los recibos normales seleccionados, reemite todos los recibos
     * devueltos si se solicita, crea un lote y escribe su fichero SEPA.
     *
     * <p>Todo se ejecuta en una única transacción. Si falla la escritura del
     * fichero o cualquier operación de base de datos, no se conserva ningún
     * cambio.</p>
     */
    GenerationResult generateAndIssueBatch(
            List<PendingReceiptKey> keys,
            boolean includeIncorrientes,
            Path exportDirectory);

    List<YearMonth> findReceiptMonths();

    List<ReceiptView> findReceipts(Integer memberId, YearMonth month, Integer courseId,
                                   ReceiptStatus status);

    List<Receipt> findInTimeInterval(LocalDate start, LocalDate end);
}
