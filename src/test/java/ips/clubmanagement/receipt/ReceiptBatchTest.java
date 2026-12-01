package ips.clubmanagement.receipt;

import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchDto;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway.ReceiptBatchItemDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway.RetroactiveFeeDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.ReceiptStatus;
import ips.clubmanagement.model.entity.ReturnReason;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankResponseDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptService.GenerationResult;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReceiptView;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReturnedReceipt;
import ips.clubmanagement.model.service.receipt.ReissueSurcharge;
import ips.clubmanagement.model.service.receipt.commands.FindPendingMonths;
import ips.clubmanagement.model.service.receipt.commands.FindPendingReceipts;
import ips.clubmanagement.model.service.receipt.commands.FindReceiptBatchDetails;
import ips.clubmanagement.model.service.receipt.commands.FindReceipts;
import ips.clubmanagement.model.service.receipt.commands.FindReturnedReceipts;
import ips.clubmanagement.model.service.receipt.commands.GenerateAndIssueBatch;
import ips.clubmanagement.model.service.receipt.commands.SimulateBankResponse;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReceiptBatchTest {

    @TempDir
    Path exportDirectory;

    private Connection conn;
    private LocalDate currentMonth;
    private LocalDate previousMonth;

    @BeforeEach
    void prepareDatabase() throws Exception {
        conn = DriverManager.getConnection("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL");
        runScript("src/main/resources/sqlScripts/reset.sql");

        currentMonth = LocalDate.now().withDayOfMonth(1);
        previousMonth = currentMonth.minusMonths(1);

        sql("INSERT INTO team(id,name) VALUES (1,'Equipo')");
        sql("INSERT INTO employee(id,name,role,is_active,team_id) VALUES (1,'Entrenador','TRAINER',TRUE,1)");
        sql("INSERT INTO facility(id,name,type,team_id) VALUES (1,'Piscina','POOL',1)");
        sql("INSERT INTO course(id,name,sport,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                        + "VALUES (1,'Natación','Natación','Natación',?,?,TRUE,FALSE,FALSE,FALSE,FALSE,FALSE,'17:00','18:00',10,1,1)",
                currentMonth.minusMonths(2), currentMonth.plusMonths(2));
        sql("INSERT INTO course(id,name,sport,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                        + "VALUES (2,'AquaGym','Aquagym','AquaGym',?,?,FALSE,TRUE,FALSE,FALSE,FALSE,FALSE,'18:00','19:00',10,1,1)",
                currentMonth.minusMonths(2), currentMonth.plusMonths(2));
        sql("INSERT INTO course(id,name,sport,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                        + "VALUES (3,'Tenis','Tenis','Tenis',?,?,FALSE,FALSE,FALSE,FALSE,FALSE,TRUE,'10:00','11:30',10,1,1)",
                currentMonth.minusMonths(2), currentMonth.plusMonths(2));

        insertMember(1, "Carlos García", "ES9121000418450200051332", "12345678Z");
        insertMember(2, "Laura Martínez", "ES7620770024003102575766", "87654321X");
        insertMember(3, "Miguel López", "ES6000491500051234567892", "23456789D");

        insertInscription(1, 1, currentMonth);
        insertInscription(1, 2, currentMonth);
        insertInscription(2, 2, currentMonth);
        insertInscription(3, 3, currentMonth);
        insertInscription(1, 1, previousMonth);

        System.setProperty("sepa.export.dir", exportDirectory.toString());
    }

    @AfterEach
    void closeDatabase() throws Exception {
        System.clearProperty("sepa.export.dir");
        System.clearProperty(ReissueSurcharge.PROPERTY);
        if (conn != null) {
            conn.close();
        }
    }

    @Test
    void generaRecibosYLoteConFicheroSepaEnUnaSolaOperacion() throws Exception {
        GenerationResult result = execute(new GenerateAndIssueBatch(
                pendingKeys(), false, exportDirectory));

        assertEquals(4, result.normalCount());
        assertEquals(0, result.incorrienteCount());
        assertEquals(4, result.totalCount());
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt"));
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt_batch_item"));
        assertEquals(4L, count("SELECT COUNT(*) FROM bank_files"));
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt WHERE status <> 'ISSUED'"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt WHERE claim_count <> 0"));
        assertEquals(1, result.fileNames().size());
        assertTrue(Files.exists(exportDirectory.resolve(result.fileNames().get(0))));

        int currentMember1 = receiptId(1, currentMonth, 0);
        assertEquals(50.0, doubleValue("SELECT amount FROM receipt WHERE id = ?", currentMember1));
        assertEquals(2L, count("SELECT COUNT(*) FROM receipt_course WHERE receipt_id = ?", currentMember1));

        assertThrows(BusinessException.class, () -> execute(new GenerateAndIssueBatch(
                pendingKeys(), false, exportDirectory)));
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt"));
    }

    @Test
    void incluyeRecibosNormalesYReemisionesEnElMismoLoteYFicheroSepa() throws Exception {
        int original = insertReceipt(1, previousMonth, 25.0, ReceiptStatus.RETURNED, 0,
                new int[]{1}, new double[]{25.0});

        GenerationResult result = execute(new GenerateAndIssueBatch(
                pendingKeys(), true, exportDirectory));

        assertEquals(3, result.normalCount());
        assertEquals(1, result.incorrienteCount());
        assertEquals(4, result.totalCount());
        assertEquals(128.75, result.totalAmount());
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt_batch_item"));
        assertEquals(4L, count("SELECT COUNT(*) FROM bank_files"));
        assertEquals(1, result.fileNames().size());

        BatchDetails details = new FindReceiptBatchDetails(result.batchId()).execute(conn);
        assertEquals(4, details.receiptCount());
        assertEquals(1, details.receipts().stream()
                .filter(receipt -> receipt.claimCount() == 1)
                .count());
        assertEquals("RECLAMADO", stringValue(
                "SELECT status FROM receipt WHERE id = ?", original));
        assertEquals("ISSUED", stringValue(
                "SELECT status FROM receipt WHERE id = ?", receiptId(1, previousMonth, 1)));
    }

    @Test
    void reemiteTodosLosDevueltosYLosMarcaReclamados() throws Exception {
        int original = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.RETURNED, 0,
                new int[]{1, 2}, new double[]{25.0, 25.0});

        List<ReturnedReceipt> preview = new FindReturnedReceipts().execute(conn);
        assertEquals(1, preview.size());
        assertEquals(57.50, preview.get(0).newAmount());
        assertEquals(7.50, preview.get(0).surcharge());
        assertTrue(preview.get(0).concept().contains("Recargo por devolución (15%): 7,50 €"));

        GenerationResult result = execute(new GenerateAndIssueBatch(
                List.of(), true, exportDirectory));

        assertEquals(0, result.normalCount());
        assertEquals(1, result.incorrienteCount());
        assertEquals(57.50, result.totalAmount());
        assertEquals("RECLAMADO", stringValue(
                "SELECT status FROM receipt WHERE id = ?", original));
        assertEquals(1L, count(
                "SELECT COUNT(*) FROM receipt WHERE member_id = 1 AND value_date = ? AND claim_count = 1",
                currentMonth));
        int reissue = receiptId(1, currentMonth, 1);
        assertEquals(57.50, doubleValue("SELECT amount FROM receipt WHERE id = ?", reissue));
        assertEquals("ISSUED", stringValue("SELECT status FROM receipt WHERE id = ?", reissue));
        assertEquals(2L, count("SELECT COUNT(*) FROM receipt_course WHERE receipt_id = ?", reissue));
        assertEquals(0L, count("SELECT COUNT(*) FROM retroactive_fee WHERE receipt_id = ?", reissue));
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch_item WHERE receipt_id = ?", reissue));
        assertEquals(1L, count("SELECT COUNT(*) FROM bank_files WHERE receipt_id = ?", reissue));
    }

    @Test
    void aplicaRecargoCompuestoSobreReemisionesSucesivas() throws Exception {
        int original = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.RETURNED, 0,
                new int[]{1}, new double[]{50.0});

        GenerationResult first = execute(new GenerateAndIssueBatch(
                List.of(), true, exportDirectory));
        assertEquals(1, first.incorrienteCount());
        int firstReissue = receiptId(1, currentMonth, 1);
        assertEquals(57.50, doubleValue("SELECT amount FROM receipt WHERE id = ?", firstReissue));

        setStatus(firstReissue, ReceiptStatus.RETURNED);

        ReturnedReceipt preview = new FindReturnedReceipts().execute(conn).get(0);
        assertEquals(66.13, preview.newAmount());
        assertEquals(8.63, preview.surcharge());
        assertTrue(preview.concept().contains("8,63"));

        GenerationResult second = execute(new GenerateAndIssueBatch(
                List.of(), true, exportDirectory));
        assertEquals(1, second.incorrienteCount());

        int secondReissue = receiptId(1, currentMonth, 2);
        assertEquals(66.13, doubleValue("SELECT amount FROM receipt WHERE id = ?", secondReissue));
        assertEquals("RECLAMADO", stringValue(
                "SELECT status FROM receipt WHERE id = ?", firstReissue));
        assertEquals("RECLAMADO", stringValue(
                "SELECT status FROM receipt WHERE id = ?", original));
        assertEquals(3L, count("SELECT COUNT(*) FROM receipt WHERE member_id = 1 AND value_date = ?",
                currentMonth));

        ReceiptView secondView = new FindReceipts(null, null, null, null).execute(conn).stream()
                .filter(view -> view.claimCount() == 2)
                .findFirst()
                .orElseThrow();
        assertTrue(secondView.concept().contains("8,63"));
        assertFalse(secondView.concept().contains("16,13"));

        BatchDetails secondDetails = new FindReceiptBatchDetails(second.batchId()).execute(conn);
        assertTrue(secondDetails.receipts().get(0).concept().contains("8,63"));
    }

    @Test
    void usaElPorcentajeConfiguradoYRedondeaHalfUpADosDecimales() throws Exception {
        System.setProperty(ReissueSurcharge.PROPERTY, "0.20");
        insertReceipt(1, currentMonth, 25.05, ReceiptStatus.RETURNED, 0,
                new int[]{1}, new double[]{25.05});

        GenerationResult result = execute(new GenerateAndIssueBatch(
                List.of(), true, exportDirectory));

        assertEquals(1, result.incorrienteCount());
        int reissue = receiptId(1, currentMonth, 1);
        assertEquals(30.06, doubleValue("SELECT amount FROM receipt WHERE id = ?", reissue));
        assertTrue(new FindReturnedReceipts().execute(conn).isEmpty());
    }

    @Test
    void mantieneElRecargoPorDefectoDelQuincePorCiento() {
        System.clearProperty(ReissueSurcharge.PROPERTY);
        assertEquals(0.15, ReissueSurcharge.rate());
        assertEquals(57.50, ReissueSurcharge.apply(50.0));
        assertEquals(28.81, ReissueSurcharge.apply(25.05));
    }

    @Test
    void siNoHayDevolucionesGeneraSoloLosNormalesSeleccionados() throws Exception {
        GenerationResult result = execute(new GenerateAndIssueBatch(
                pendingKeys(), true, exportDirectory));

        assertEquals(4, result.normalCount());
        assertEquals(0, result.incorrienteCount());
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch"));
    }

    @Test
    void siNoHayNormalesNiDevueltosNoGeneraNada() throws Exception {
        BusinessException exception = assertThrows(BusinessException.class,
                () -> execute(new GenerateAndIssueBatch(
                        List.of(), true, exportDirectory)));

        assertTrue(exception.getMessage().contains("No hay recibos seleccionados"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(0L, count("SELECT COUNT(*) FROM bank_files"));
        try (var files = Files.list(exportDirectory)) {
            assertEquals(0L, files.count());
        }
    }

    @Test
    void fallaYNoCreaNadaSiUnSocioNoTieneIban() throws Exception {
        sql("UPDATE club_member SET iban = NULL WHERE id = 3");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> execute(new GenerateAndIssueBatch(
                        pendingKeys(), false, exportDirectory)));

        assertTrue(exception.getMessage().contains("IBAN"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(0L, count("SELECT COUNT(*) FROM bank_files"));
        try (var files = Files.list(exportDirectory)) {
            assertEquals(0L, files.count());
        }
    }

    @Test
    void laReemisionMantieneLaFechaDeValorYUsaLaFechaDeEmisionActual() throws Exception {
        insertReceipt(1, previousMonth, 25.0, ReceiptStatus.RETURNED, 0,
                new int[]{1}, new double[]{25.0});

        execute(new GenerateAndIssueBatch(List.of(), true, exportDirectory));

        int reissue = receiptId(1, previousMonth, 1);
        assertEquals(previousMonth, dateValue(
                "SELECT value_date FROM receipt WHERE id = ?", reissue));
        assertEquals(LocalDate.now(), dateValue(
                "SELECT emission_date FROM receipt WHERE id = ?", reissue));
    }

    @Test
    void laSimulacionDelBancoConservaElNumeroDeReclamacion() throws Exception {
        GenerationResult generated = execute(new GenerateAndIssueBatch(
                pendingKeys(), false, exportDirectory));
        BatchDetails details = new FindReceiptBatchDetails(generated.batchId()).execute(conn);
        int returnedId = details.receipts().get(0).id();

        BankResponseDetails response = execute(new SimulateBankResponse(
                generated.batchId(),
                Map.of(returnedId, ReturnReason.INSUFFICIENT_FUNDS),
                exportDirectory));

        assertEquals(1, response.returns().size());
        assertEquals("RETURNED", stringValue("SELECT status FROM receipt WHERE id = ?", returnedId));
        assertEquals(0.0, doubleValue("SELECT claim_count FROM receipt WHERE id = ?", returnedId));
        assertNotNull(new FindReceiptBatchDetails(generated.batchId()).execute(conn)
                .bankResponseFileName());

        assertEquals(1, new FindReturnedReceipts().execute(conn).size());
        execute(new GenerateAndIssueBatch(List.of(), true, exportDirectory));
        assertEquals(1L, count(
                "SELECT COUNT(*) FROM receipt WHERE member_id = ? AND value_date = ? AND claim_count = 1",
                details.receipts().get(0).memberId(),
                details.receipts().get(0).valueDate()));
        BatchDetails oldBatchAfterReissue = new FindReceiptBatchDetails(generated.batchId()).execute(conn);
        assertNotNull(oldBatchAfterReissue.bankResponseFileName());
        assertEquals(ReceiptStatus.RECLAMADO, oldBatchAfterReissue.receipts().stream()
                .filter(receipt -> receipt.id() == returnedId)
                .findFirst()
                .orElseThrow()
                .status());
    }

    @Test
    void laConsultaMuestraTipoYNumeroDeReclamacionYElConceptoDelRecargo() throws Exception {
        int original = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.RETURNED, 0,
                new int[]{1, 2}, new double[]{25.0, 25.0});
        execute(new GenerateAndIssueBatch(List.of(), true, exportDirectory));

        List<ReceiptView> views = new FindReceipts(null, null, null, null).execute(conn);
        ReceiptView claimed = views.stream()
                .filter(view -> view.id() == original)
                .findFirst()
                .orElseThrow();
        assertEquals(ReceiptStatus.RECLAMADO, claimed.status());
        assertEquals(0, claimed.claimCount());
        assertFalse(claimed.isIncorriente());

        ReceiptView reissue = views.stream()
                .filter(view -> view.claimCount() == 1)
                .findFirst()
                .orElseThrow();
        assertEquals(ReceiptStatus.ISSUED, reissue.status());
        assertTrue(reissue.isIncorriente());
        assertTrue(reissue.concept().contains("Recargo por devolución (15%)"));
        assertTrue(reissue.concept().contains("7,50"));
    }

    @Test
    void elConceptoConservaLineasYElSepaUsaUnaSolaLineaTambienEnReemisiones() throws Exception {
        int original = insertReceipt(1, currentMonth, 75.0, ReceiptStatus.RETURNED, 0,
                new int[]{1, 2}, new double[]{50.0, 25.0});
        Factories.persistence.createRetroactiveFeeGateway().insert(
                new RetroactiveFeeDto(
                        null, 1, 1, previousMonth, currentMonth, 25.0, original),
                conn);

        GenerationResult result = execute(new GenerateAndIssueBatch(
                List.of(), true, exportDirectory));
        int reissue = receiptId(1, currentMonth, 1);

        ReceiptView view = new FindReceipts(null, null, null, null).execute(conn).stream()
                .filter(item -> item.id() == reissue)
                .findFirst()
                .orElseThrow();
        assertTrue(view.concept().contains("\n"));
        assertTrue(view.concept().contains("cuota retroactiva"));
        assertTrue(view.concept().contains("Recargo por devolución"));

        String fileName = result.fileNames().get(0);
        String xml = Files.readString(exportDirectory.resolve(fileName));
        String remittance = extractElement(xml, "Ustrd");
        assertFalse(remittance.contains("\n"));
        assertTrue(remittance.contains(" | "));
        assertTrue(remittance.contains("cuota retroactiva"));
        assertTrue(remittance.contains("Recargo por devolución"));
    }

    @Test
    void rechazaRecibosDeMesesFuturosYNoLosMuestraComoPendientes() throws Exception {
        LocalDate nextMonth = currentMonth.plusMonths(1);
        insertInscription(2, 1, nextMonth);

        List<PendingReceipt> pending = new FindPendingReceipts(null, null, null).execute(conn);
        assertFalse(pending.stream().anyMatch(item ->
                YearMonth.from(item.valueDate()).equals(YearMonth.from(nextMonth))));

        List<YearMonth> pendingMonths = new FindPendingMonths().execute(conn);
        assertFalse(pendingMonths.contains(YearMonth.from(nextMonth)));

        assertThrows(BusinessException.class,
                () -> execute(new GenerateAndIssueBatch(
                        List.of(new PendingReceiptKey(2, nextMonth)),
                        false,
                        exportDirectory)));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt"));
    }

    @Test
    void elScriptDeDatosDeEjemploSeEjecutaConElNuevoModelo() throws Exception {
        try (Connection populateConn = DriverManager.getConnection(
                "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL")) {
            try (var reset = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/reset.sql"))) {
                RunScript.execute(populateConn, reset);
            }
            try (var populate = Files.newBufferedReader(Path.of("src/main/resources/sqlScripts/populate.sql"))) {
                RunScript.execute(populateConn, populate);
            }

            assertEquals(12L, countOn(populateConn, "SELECT COUNT(*) FROM receipt"));
            assertEquals(16L, countOn(populateConn, "SELECT COUNT(*) FROM receipt_course"));
            assertEquals(4L, countOn(populateConn,
                    "SELECT COUNT(*) FROM receipt WHERE status = 'GENERATED'"));
            assertEquals(3L, countOn(populateConn,
                    "SELECT COUNT(*) FROM receipt WHERE status = 'RETURNED'"));
            assertEquals(0L, countOn(populateConn,
                    "SELECT COUNT(*) FROM club_member WHERE iban IS NULL OR iban = ''"));

            List<PendingReceipt> pending = new FindPendingReceipts(null, null, null)
                    .execute(populateConn);
            assertEquals(13, pending.size());
            assertEquals(3, new FindReturnedReceipts().execute(populateConn).size());

            int newReceiptId = Factories.persistence.createReceiptGateway().insert(
                    new ReceiptDto(
                            null,
                            6,
                            LocalDate.now(),
                            currentMonth.plusMonths(1),
                            25.0,
                            ReceiptStatus.ISSUED.name(),
                            0
                    ),
                    populateConn
            );
            assertTrue(newReceiptId > 12);
        }
    }

    private <T> T execute(Command<T> command) {
        try {
            boolean autoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T result = command.execute(conn);
                conn.commit();
                return result;
            } catch (RuntimeException exception) {
                conn.rollback();
                throw exception;
            } finally {
                conn.setAutoCommit(autoCommit);
            }
        } catch (SQLException exception) {
            throw new RuntimeException(exception);
        }
    }

    private List<PendingReceiptKey> pendingKeys() throws SQLException {
        return new FindPendingReceipts(null, null, null).execute(conn).stream()
                .map(pending -> new PendingReceiptKey(
                        pending.memberId(), pending.valueDate()))
                .toList();
    }

    private String extractElement(String xml, String element) {
        var matcher = java.util.regex.Pattern
                .compile("<" + element + ">(.*?)</" + element + ">",
                        java.util.regex.Pattern.DOTALL)
                .matcher(xml);
        assertTrue(matcher.find(), "No se encontró el elemento " + element);
        return matcher.group(1);
    }

    private void insertMember(int id, String name, String iban, String nif) throws SQLException {
        sql("INSERT INTO club_member(id,name,birth_date,large_family,iban,nif) VALUES (?,?,?,?,?,?)",
                id, name, LocalDate.of(1990, 1, 1), false, iban, nif);
    }

    private void insertInscription(int memberId, int courseId, LocalDate month) throws SQLException {
        sql("INSERT INTO inscriptions(member_id,course_id,inscription_date,inscription_month) VALUES (?,?,?,?)",
                memberId, courseId, month, month);
    }

    private int insertReceipt(int memberId, LocalDate valueDate, double amount,
                              ReceiptStatus status, int claimCount,
                              int[] courseIds, double[] courseAmounts)
            throws SQLException {
        int receiptId = Factories.persistence.createReceiptGateway().insert(
                new ReceiptDto(
                        null,
                        memberId,
                        LocalDate.now(),
                        valueDate,
                        amount,
                        status.name(),
                        claimCount
                ),
                conn
        );
        for (int i = 0; i < courseIds.length; i++) {
            Factories.persistence.createReceiptCourseGateway().insert(
                    new ReceiptCourseDto(null, receiptId, courseIds[i], courseAmounts[i]), conn);
        }
        return receiptId;
    }

    private void setStatus(int receiptId, ReceiptStatus status) throws SQLException {
        ReceiptDto receipt = Factories.persistence.createReceiptGateway()
                .findById(receiptId, conn)
                .orElseThrow();
        Factories.persistence.createReceiptGateway().update(
                new ReceiptDto(
                        receipt.id(),
                        receipt.memberId(),
                        receipt.emissionDate(),
                        receipt.valueDate(),
                        receipt.amount(),
                        status.name(),
                        receipt.claimCount()
                ),
                conn
        );
    }

    private int receiptId(int memberId, LocalDate valueDate, int claimCount) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT id FROM receipt WHERE member_id = ? AND value_date = ? AND claim_count = ?")) {
            statement.setInt(1, memberId);
            statement.setObject(2, valueDate);
            statement.setInt(3, claimCount);
            try (ResultSet result = statement.executeQuery()) {
                assertTrue(result.next(), "No se encontró el recibo");
                return result.getInt(1);
            }
        }
    }

    private void runScript(String path) throws Exception {
        try (var reader = Files.newBufferedReader(Path.of(path))) {
            RunScript.execute(conn, reader);
        }
    }

    private void sql(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            statement.executeUpdate();
        }
    }

    private long count(String query, Object... values) throws SQLException {
        return countOn(conn, query, values);
    }

    private long countOn(Connection connection, String query, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getLong(1);
            }
        }
    }

    private double doubleValue(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getDouble(1);
            }
        }
    }

    private String stringValue(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getString(1);
            }
        }
    }

    private LocalDate dateValue(String query, Object... values) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(query)) {
            for (int i = 0; i < values.length; i++) {
                statement.setObject(i + 1, values[i]);
            }
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getObject(1, LocalDate.class);
            }
        }
    }
}
