package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankReturn;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/**
 * Genera el fichero XML simulado de respuesta del banco.
 *
 * <p>El fichero contiene únicamente los recibos que el banco no ha podido
 * cobrar. Cada recibo devuelto se representa con un elemento {@code <Return>},
 * por lo que una misma respuesta puede contener varios rechazos.</p>
 */
public final class BankResponseFileGenerator {

    private BankResponseFileGenerator() {
    }

    public static String fileName(int batchId) {
        return "respuesta_lote_" + batchId + ".xml";
    }

    public static String generate(
            int batchId,
            LocalDate responseDate,
            List<BankReturn> returns) {

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<BankResponse version=\"1.0\">\n");
        appendElement(xml, 2, "BatchId", String.valueOf(batchId));
        appendElement(xml, 2, "OriginalMessageId", "LOTE-" + batchId);
        appendElement(xml, 2, "ResponseDate", responseDate.toString());

        for (BankReturn returned : returns) {
            xml.append("  <Return>\n");
            appendElement(xml, 4, "ReceiptId", String.valueOf(returned.receiptId()));
            appendElement(xml, 4, "EndToEndId", "REC-" + returned.receiptId());
            appendElement(xml, 4, "MemberId", String.valueOf(returned.memberId()));
            appendElement(xml, 4, "MemberName", returned.memberName());
            appendElement(xml, 4, "Iban", normalizeIban(returned.iban()));
            appendElement(xml, 4, "Amount", amount(returned.amount()));
            appendElement(xml, 4, "Concept", returned.concept());
            appendElement(xml, 4, "ValueDate", returned.valueDate().toString());
            appendElement(xml, 4, "EmissionDate", returned.emissionDate().toString());
            appendElement(xml, 4, "ReasonCode", returned.reasonCode());
            appendElement(xml, 4, "Reason", returned.reason());
            xml.append("  </Return>\n");
        }

        xml.append("</BankResponse>\n");
        return xml.toString();
    }

    private static void appendElement(StringBuilder xml, int indent, String name, String value) {
        xml.append(" ".repeat(indent))
                .append('<').append(name).append('>')
                .append(escape(value))
                .append("</").append(name).append(">\n");
    }

    private static String amount(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static String normalizeIban(String value) {
        return value == null ? "" : value.replace(" ", "").trim().toUpperCase(Locale.ROOT);
    }

    private static String escape(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
