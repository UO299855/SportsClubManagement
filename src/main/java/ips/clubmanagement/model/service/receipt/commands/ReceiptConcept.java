package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.model.service.receipt.ReissueSurcharge;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Construye el concepto legible de un recibo a partir de sus cursillos
 * normales y de sus cuotas retroactivas. Las líneas se separan con saltos
 * de línea; el generador SEPA las convierte a una sola línea.
 */
final class ReceiptConcept {

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MM/yyyy");

    private ReceiptConcept() {
    }

    static String format(
            List<ReceiptCourseDto> lines,
            List<RetroactiveFeeDto> fees,
            Map<Integer, String> courseNames) {
        List<String> concepts = new ArrayList<>();
        for (ReceiptCourseDto line : lines) {
            concepts.add(courseName(line.courseId(), courseNames));
        }
        for (RetroactiveFeeDto fee : fees) {
            concepts.add(courseName(fee.courseId(), courseNames)
                    + " (cuota retroactiva " + fee.originMonth().format(MONTH_FORMAT) + ")");
        }
        concepts.sort(String.CASE_INSENSITIVE_ORDER);
        return concepts.isEmpty() ? "Cuota mensual" : String.join("\n", concepts);
    }

    /**
     * Concepto de una reemisión: los conceptos del recibo base seguidos del
     * recargo incremental de esta reemisión.
     */
    static String formatIncorriente(
            List<ReceiptCourseDto> baseLines,
            List<RetroactiveFeeDto> baseFees,
            Map<Integer, String> courseNames,
            double surcharge) {
        return format(baseLines, baseFees, courseNames)
                + "\n" + ReissueSurcharge.conceptLine(surcharge);
    }

    private static String courseName(Integer courseId, Map<Integer, String> courseNames) {
        return courseNames.getOrDefault(courseId, "Cursillo " + courseId);
    }
}
