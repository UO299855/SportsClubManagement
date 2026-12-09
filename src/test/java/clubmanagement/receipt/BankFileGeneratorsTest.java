package clubmanagement.receipt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import clubmanagement.model.service.receipt.BankResponseFileGenerator;
import clubmanagement.model.service.receipt.ReceiptBatchService.BankReturn;
import clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator;
import clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Creditor;
import clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Debtor;
import clubmanagement.model.service.receipt.SepaDirectDebitFileGenerator.Transaction;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Pruebas de caracterización de los generadores de ficheros bancarios (SEPA y respuesta del banco).
 * Comparan el XML completo con un fichero de referencia revisado a mano, de modo que cualquier
 * cambio en un elemento, una normalización o un escape se detecta.
 */
class BankFileGeneratorsTest {

    private static String golden(String name) throws IOException {
        try (var in = BankFileGeneratorsTest.class.getResourceAsStream("/golden/" + name)) {
            // El generador usa siempre '\n'; se normaliza por si el fichero se descargó con CRLF.
            return new String(in.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    @Test
    void sepaFileNormalizesEscapesAndTruncates() throws IOException {
        var creditor = new Creditor("Club <Test> & \"Co\"", "es91 2100 0418 4502 0005 1332", "caixesbb xxx",
                "ES98ZZZ09999999999");
        var withNif = new Debtor(7, "Ana O'Neil", " 12345678z ", "es12 3456 7890 1234 5678 9012");
        var blankNif = new Debtor(9, "Luis", "  ", "ES0000000000000000000000");
        var empty = new Debtor(10, null, null, null);
        var transactions = List.of(
                new Transaction(11, 12.5, "Cuota\nmarzo   2026", LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 10),
                        withNif),
                new Transaction(12, 1234.567, "x".repeat(200), LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 11),
                        blankNif),
                new Transaction(13, 0.005, null, LocalDate.of(2026, 3, 3), LocalDate.of(2026, 3, 12), empty));

        assertEquals(golden("sepa-direct-debit.xml"), SepaDirectDebitFileGenerator.generate(5,
                LocalDateTime.of(2026, 3, 4, 5, 6, 7), creditor, transactions));
    }

    @Test
    void bankResponseListsEveryReturnEscapedAndNamesTheFile() throws IOException {
        var first = new BankReturn(11, 7, "Ana <A>", "es12 3456 7890 1234 5678 9012", 12.5, "Cuota & más",
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 1), "AC01", "Cuenta \"inválida\"");
        var second = new BankReturn(12, 9, null, null, 0.005, null, LocalDate.of(2026, 3, 11),
                LocalDate.of(2026, 3, 2), "MS03", "It's");

        assertEquals(golden("bank-response.xml"),
                BankResponseFileGenerator.generate(5, LocalDate.of(2026, 3, 5), List.of(first, second)));
        assertEquals(golden("bank-response-empty.xml"),
                BankResponseFileGenerator.generate(6, LocalDate.of(2026, 3, 5), List.of()));
        assertEquals("respuesta_lote_5.xml", BankResponseFileGenerator.fileName(5));
    }
}
