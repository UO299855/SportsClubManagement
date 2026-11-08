package ips.clubmanagement.model.service.receipt;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Genera un fichero SEPA de adeudos directos (pain.008.001.02, esquema CORE).
 *
 * <p>Cada fichero corresponde a un lote completo y contiene un único
 * {@code PmtInf} con todas las transacciones del lote. Un mismo {@code PmtInf}
 * puede incluir varios deudores. Se usa la secuencia OOFF porque cada recibo
 * mensual se tramita como un adeudo puntual.</p>
 */
public final class SepaDirectDebitFileGenerator {

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private SepaDirectDebitFileGenerator() {
    }

    public record Creditor(String name, String iban, String bic, String creditorIdentifier) {
    }

    public record Debtor(Integer memberId, String name, String nif, String iban) {
    }

    public record Transaction(
            Integer receiptId,
            double amount,
            String concept,
            java.time.LocalDate emissionDate,
            java.time.LocalDate valueDate,
            Debtor debtor) {
    }

    public static String generate(
            int batchId,
            LocalDateTime createdAt,
            Creditor creditor,
            List<Transaction> transactions) {

        String messageId = "LOTE-" + batchId;
        String paymentInfoId = messageId + "-PMT";
        String collectionDate = createdAt.toLocalDate().toString();
        String creationDateTime = createdAt.format(DATE_TIME_FORMAT);
        double controlSum = transactions.stream().mapToDouble(Transaction::amount).sum();

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<Document xmlns=\"urn:iso:std:iso:20022:tech:xsd:pain.008.001.02\" ");
        xml.append("xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\" ");
        xml.append("xsi:schemaLocation=\"urn:iso:std:iso:20022:tech:xsd:pain.008.001.02 ");
        xml.append("pain.008.001.02.xsd\">\n");
        xml.append("  <CstmrDrctDbtInitn>\n");

        xml.append("    <GrpHdr>\n");
        appendElement(xml, 6, "MsgId", messageId);
        appendElement(xml, 6, "CreDtTm", creationDateTime);
        appendElement(xml, 6, "NbOfTxs", String.valueOf(transactions.size()));
        appendElement(xml, 6, "CtrlSum", amount(controlSum));
        xml.append("      <InitgPty>\n");
        appendElement(xml, 8, "Nm", creditor.name());
        xml.append("      </InitgPty>\n");
        xml.append("    </GrpHdr>\n");

        xml.append("    <PmtInf>\n");
        appendElement(xml, 6, "PmtInfId", paymentInfoId);
        appendElement(xml, 6, "PmtMtd", "DD");
        appendElement(xml, 6, "NbOfTxs", String.valueOf(transactions.size()));
        appendElement(xml, 6, "CtrlSum", amount(controlSum));
        xml.append("      <PmtTpInf>\n");
        xml.append("        <SvcLvl>\n");
        appendElement(xml, 10, "Cd", "SEPA");
        xml.append("        </SvcLvl>\n");
        xml.append("        <LclInstrm>\n");
        appendElement(xml, 10, "Cd", "CORE");
        xml.append("        </LclInstrm>\n");
        appendElement(xml, 8, "SeqTp", "OOFF");
        xml.append("      </PmtTpInf>\n");
        appendElement(xml, 6, "ReqdColltnDt", collectionDate);

        xml.append("      <Cdtr>\n");
        appendElement(xml, 8, "Nm", creditor.name());
        xml.append("      </Cdtr>\n");
        xml.append("      <CdtrAcct>\n");
        xml.append("        <Id>\n");
        appendElement(xml, 10, "IBAN", normalize(creditor.iban()));
        xml.append("        </Id>\n");
        xml.append("      </CdtrAcct>\n");
        xml.append("      <CdtrAgt>\n");
        xml.append("        <FinInstnId>\n");
        appendElement(xml, 10, "BIC", normalize(creditor.bic()));
        xml.append("        </FinInstnId>\n");
        xml.append("      </CdtrAgt>\n");
        appendElement(xml, 6, "ChrgBr", "SLEV");
        xml.append("      <CdtrSchmeId>\n");
        xml.append("        <Id>\n");
        xml.append("          <PrvtId>\n");
        xml.append("            <Othr>\n");
        appendElement(xml, 14, "Id", creditor.creditorIdentifier());
        xml.append("              <SchmeNm>\n");
        appendElement(xml, 16, "Prtry", "SEPA");
        xml.append("              </SchmeNm>\n");
        xml.append("            </Othr>\n");
        xml.append("          </PrvtId>\n");
        xml.append("        </Id>\n");
        xml.append("      </CdtrSchmeId>\n");

        for (Transaction transaction : transactions) {
            appendTransaction(xml, createdAt, transaction);
        }

        xml.append("    </PmtInf>\n");
        xml.append("  </CstmrDrctDbtInitn>\n");
        xml.append("</Document>\n");
        return xml.toString();
    }

    private static void appendTransaction(
            StringBuilder xml,
            LocalDateTime createdAt,
            Transaction transaction) {

        Debtor debtor = transaction.debtor();
        String endToEndId = "REC-" + transaction.receiptId();
        String mandateId = "MANDATE-" + debtor.memberId();
        String signatureDate = createdAt.toLocalDate().toString();
        String remittance = "Recibo " + transaction.receiptId() + " - "
                + sanitizeConcept(transaction.concept())
                + " - Emision: " + transaction.emissionDate()
                + " - Valor: " + transaction.valueDate();

        xml.append("      <DrctDbtTxInf>\n");
        xml.append("        <PmtId>\n");
        appendElement(xml, 10, "EndToEndId", endToEndId);
        xml.append("        </PmtId>\n");
        xml.append("        <InstdAmt Ccy=\"EUR\">").append(amount(transaction.amount())).append("</InstdAmt>\n");
        xml.append("        <DrctDbtTx>\n");
        xml.append("          <MndtRltdInf>\n");
        appendElement(xml, 12, "MndtId", mandateId);
        appendElement(xml, 12, "DtOfSgntr", signatureDate);
        xml.append("          </MndtRltdInf>\n");
        xml.append("        </DrctDbtTx>\n");
        xml.append("        <DbtrAgt>\n");
        xml.append("          <FinInstnId>\n");
        xml.append("            <Othr>\n");
        appendElement(xml, 14, "Id", "NOTPROVIDED");
        xml.append("            </Othr>\n");
        xml.append("          </FinInstnId>\n");
        xml.append("        </DbtrAgt>\n");
        xml.append("        <Dbtr>\n");
        appendElement(xml, 10, "Nm", debtor.name());
        if (debtor.nif() != null && !debtor.nif().isBlank()) {
            xml.append("          <Id>\n");
            xml.append("            <PrvtId>\n");
            xml.append("              <Othr>\n");
            appendElement(xml, 16, "Id", normalize(debtor.nif()));
            xml.append("                <SchmeNm>\n");
            appendElement(xml, 18, "Prtry", "NIF");
            xml.append("                </SchmeNm>\n");
            xml.append("              </Othr>\n");
            xml.append("            </PrvtId>\n");
            xml.append("          </Id>\n");
        }
        xml.append("        </Dbtr>\n");
        xml.append("        <DbtrAcct>\n");
        xml.append("          <Id>\n");
        appendElement(xml, 12, "IBAN", normalize(debtor.iban()));
        xml.append("          </Id>\n");
        xml.append("        </DbtrAcct>\n");
        xml.append("        <RmtInf>\n");
        appendElement(xml, 10, "Ustrd", truncate(remittance, 140));
        xml.append("        </RmtInf>\n");
        xml.append("      </DrctDbtTxInf>\n");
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

    private static String normalize(String value) {
        return value == null ? "" : value.replace(" ", "").trim().toUpperCase(Locale.ROOT);
    }

    private static String sanitizeConcept(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replaceAll("\\R", " | ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static String truncate(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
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
