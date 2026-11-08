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
import ips.clubmanagement.model.service.course.commands.AddMemberToCourse;
import ips.clubmanagement.model.service.course.commands.RemoveMemberFromCourse;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BankResponseDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchDetails;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService.BatchSummary;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceipt;
import ips.clubmanagement.model.service.receipt.ReceiptService.PendingReceiptKey;
import ips.clubmanagement.model.service.receipt.ReceiptService.ReceiptView;
import ips.clubmanagement.model.service.receipt.commands.CreateReceiptBatch;
import ips.clubmanagement.model.service.receipt.commands.FindAllReceiptBatches;
import ips.clubmanagement.model.service.receipt.commands.FindPendingMonths;
import ips.clubmanagement.model.service.receipt.commands.FindPendingReceipts;
import ips.clubmanagement.model.service.receipt.commands.FindPendingReceiptsForBatch;
import ips.clubmanagement.model.service.receipt.commands.FindReceiptBatchDetails;
import ips.clubmanagement.model.service.receipt.commands.FindReceipts;
import ips.clubmanagement.model.service.receipt.commands.GenerateReceipts;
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
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
        sql("INSERT INTO course(id,name,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                + "VALUES (1,'Natación','Natación',?,?,TRUE,FALSE,FALSE,FALSE,FALSE,FALSE,'17:00','18:00',10,1,1)",
                currentMonth.minusMonths(2), currentMonth.plusMonths(2));
        sql("INSERT INTO course(id,name,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                + "VALUES (2,'AquaGym','AquaGym',?,?,FALSE,TRUE,FALSE,FALSE,FALSE,FALSE,'18:00','19:00',10,1,1)",
                currentMonth.minusMonths(2), currentMonth.plusMonths(2));
        sql("INSERT INTO course(id,name,description,start_date,end_date,monday,tuesday,wednesday,thursday,friday,saturday,start_time,end_time,max_places,trainer_id,facility_id) "
                + "VALUES (3,'Tenis','Tenis',?,?,FALSE,FALSE,FALSE,FALSE,FALSE,TRUE,'10:00','11:30',10,1,1)",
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
        if (conn != null) {
            conn.close();
        }
    }

    @Test
    void generaUnReciboPorSocioYMesAgrupandoCursillos() throws Exception {
        List<PendingReceiptKey> keys = pendingKeys();

        int generated = new GenerateReceipts(keys).execute(conn);

        assertEquals(4, generated);
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt"));
        assertEquals(5L, count("SELECT COUNT(*) FROM receipt_course"));

        int currentMember1 = receiptId(1, currentMonth);
        assertEquals(50.0, doubleValue("SELECT amount FROM receipt WHERE id = ?", currentMember1));
        assertEquals(2L, count("SELECT COUNT(*) FROM receipt_course WHERE receipt_id = ?", currentMember1));
        assertEquals(25.0, doubleValue(
                "SELECT amount FROM receipt WHERE member_id = 2 AND value_date = ?", currentMonth));

        assertThrows(BusinessException.class,
                () -> new GenerateReceipts(pendingKeys()).execute(conn));
        assertEquals(4L, count("SELECT COUNT(*) FROM receipt"));
    }

    @Test
    void losPendientesDeGeneracionAgrupanCursillosYExcluyenRecibosExistentes() throws Exception {
        List<PendingReceipt> pending = new FindPendingReceipts(null, null, null).execute(conn);

        assertEquals(4, pending.size());
        PendingReceipt member1Current = pending.stream()
                .filter(item -> item.memberId() == 1
                        && YearMonth.from(item.valueDate()).equals(YearMonth.from(currentMonth)))
                .findFirst()
                .orElseThrow();
        assertEquals(2, member1Current.courses().size());
        assertEquals("AquaGym\nNatación", member1Current.concept());
        assertTrue(member1Current.retroactiveCharges().isEmpty());
        assertEquals(50.0, member1Current.amount());

        List<PendingReceipt> filtered = new FindPendingReceipts(null, null, 1).execute(conn);
        assertEquals(2, filtered.size());
        assertTrue(filtered.stream().allMatch(item -> item.courses().stream()
                .anyMatch(course -> course.id() == 1)));

        insertReceipt(1, currentMonth, 50.0, ReceiptStatus.GENERATED,
                new int[]{1, 2}, new double[]{25.0, 25.0});

        List<PendingReceipt> afterReceipt = new FindPendingReceipts(null, null, null).execute(conn);
        assertEquals(3, afterReceipt.size());
        assertFalse(afterReceipt.stream().anyMatch(item -> item.memberId() == 1
                && YearMonth.from(item.valueDate()).equals(YearMonth.from(currentMonth))));
    }

    @Test
    void listaPendientesDeLoteSoloGeneradosYFueraDeLotes() throws Exception {
        int pending = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.GENERATED,
                new int[]{1, 2}, new double[]{25.0, 25.0});
        int alsoPending = insertReceipt(2, currentMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{2}, new double[]{25.0});
        int returned = insertReceipt(3, currentMonth, 25.0, ReceiptStatus.RETURNED,
                new int[]{3}, new double[]{25.0});
        int previousPending = insertReceipt(1, previousMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{1}, new double[]{25.0});
        insertReceipt(2, previousMonth, 25.0, ReceiptStatus.ISSUED,
                new int[]{2}, new double[]{25.0});

        int batchId = Factories.persistence.createReceiptBatchGateway().insert(
                new ReceiptBatchDto(null, java.time.LocalDateTime.now()), conn);
        Factories.persistence.createReceiptBatchGateway().insertItem(
                new ReceiptBatchItemDto(batchId, pending), conn);

        List<ips.clubmanagement.model.service.receipt.ReceiptBatchService.PendingReceipt> result =
                new FindPendingReceiptsForBatch(null, null, null).execute(conn);
        Set<Integer> ids = new HashSet<>();
        result.forEach(item -> ids.add(item.id()));

        assertEquals(Set.of(alsoPending, previousPending), ids);
        assertFalse(ids.contains(pending));
        assertFalse(ids.contains(returned));
    }

    @Test
    void creaUnLoteConUnFicheroPorSocioYActualizaLosRecibos() throws Exception {
        int member1Current = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.GENERATED,
                new int[]{1, 2}, new double[]{25.0, 25.0});
        int member2Current = insertReceipt(2, currentMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{2}, new double[]{25.0});
        int member1Previous = insertReceipt(1, previousMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{1}, new double[]{25.0});

        BatchDetails details = new CreateReceiptBatch(
                Arrays.asList(member1Current, member2Current, member1Previous)).execute(conn);

        assertNotNull(details.id());
        assertEquals(3, details.receiptCount());
        assertEquals(100.0, details.totalAmount());
        assertEquals(2, details.fileNames().size());

        for (String fileName : details.fileNames()) {
            Path file = exportDirectory.resolve(fileName);
            assertTrue(Files.exists(file));
            String xml = Files.readString(file);
            assertTrue(xml.contains("<Document"));
            assertTrue(xml.contains("<SeqTp>OOFF</SeqTp>"));
            assertTrue(xml.contains("<Nm>"));
            assertTrue(xml.contains("<IBAN>"));
            assertTrue(xml.contains("<Id>"));
        }

        String member1File = fileNameForReceipt(member1Current);
        String member1FileAgain = fileNameForReceipt(member1Previous);
        assertEquals(member1File, member1FileAgain);
        assertTrue(member1File.contains("socio_1"));
        String member1Xml = Files.readString(exportDirectory.resolve(member1File));
        assertTrue(member1Xml.contains("<InstdAmt Ccy=\"EUR\">50.00</InstdAmt>"));
        assertTrue(member1Xml.contains("<InstdAmt Ccy=\"EUR\">25.00</InstdAmt>"));
        assertTrue(member1Xml.contains("<EndToEndId>REC-" + member1Current + "</EndToEndId>"));
        assertTrue(member1Xml.contains("<EndToEndId>REC-" + member1Previous + "</EndToEndId>"));

        String member2Xml = Files.readString(exportDirectory.resolve(fileNameForReceipt(member2Current)));
        assertTrue(member2Xml.contains("<Nm>Laura Martínez</Nm>"));
        assertTrue(member2Xml.contains("<IBAN>ES7620770024003102575766</IBAN>"));

        assertEquals("ISSUED", stringValue("SELECT status FROM receipt WHERE id = ?", member1Current));
        assertEquals("ISSUED", stringValue("SELECT status FROM receipt WHERE id = ?", member2Current));
        assertEquals("ISSUED", stringValue("SELECT status FROM receipt WHERE id = ?", member1Previous));
        assertEquals(3L, count("SELECT COUNT(*) FROM receipt_batch_item WHERE batch_id = ?", details.id()));
        assertEquals(3L, count("SELECT COUNT(*) FROM bank_files WHERE batch_id = ?", details.id()));

        List<BatchSummary> batches = new FindAllReceiptBatches().execute(conn);
        assertEquals(1, batches.size());
        assertEquals(details.id(), batches.get(0).id());
        assertEquals(3, batches.get(0).receiptCount());
        assertEquals(100.0, batches.get(0).totalAmount());

        BatchDetails loaded = new FindReceiptBatchDetails(details.id()).execute(conn);
        assertEquals(3, loaded.receiptCount());
        assertEquals(2, loaded.fileNames().size());
        assertTrue(loaded.receipts().stream()
                .allMatch(receipt -> receipt.status() == ReceiptStatus.ISSUED));
        assertTrue(loaded.receipts().stream()
                .allMatch(receipt -> receipt.fileName() != null));
    }

    @Test
    void rechazaRecibosNoPendientesDuplicadosYSeleccionesVacias() throws Exception {
        int pending = insertReceipt(1, currentMonth, 50.0, ReceiptStatus.GENERATED,
                new int[]{1, 2}, new double[]{25.0, 25.0});
        int returned = insertReceipt(3, currentMonth, 25.0, ReceiptStatus.RETURNED,
                new int[]{3}, new double[]{25.0});

        assertThrows(BusinessException.class,
                () -> new CreateReceiptBatch(List.of(returned)).execute(conn));
        assertThrows(BusinessException.class,
                () -> new CreateReceiptBatch(List.of()).execute(conn));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt_batch"));

        new CreateReceiptBatch(List.of(pending)).execute(conn);

        assertThrows(BusinessException.class,
                () -> new CreateReceiptBatch(List.of(pending)).execute(conn));
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_batch"));
    }

    @Test
    void rechazaSociosSinIbanSinCrearLoteNiFicheros() throws Exception {
        sql("UPDATE club_member SET iban = NULL WHERE id = 3");
        int receipt = insertReceipt(3, currentMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{3}, new double[]{25.0});

        BusinessException exception = assertThrows(BusinessException.class,
                () -> new CreateReceiptBatch(List.of(receipt)).execute(conn));

        assertTrue(exception.getMessage().contains("IBAN"));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt_batch"));
        assertEquals(0L, count("SELECT COUNT(*) FROM bank_files"));
        assertFalse(Files.exists(exportDirectory.resolve("lote_1_socio_3.xml")));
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

            try (var statement = populateConn.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM receipt")) {
                result.next();
                assertEquals(11, result.getInt(1));
            }
            try (var statement = populateConn.createStatement();
                 var result = statement.executeQuery("SELECT COUNT(*) FROM receipt_course")) {
                result.next();
                assertEquals(15, result.getInt(1));
            }

            List<PendingReceipt> pending = new FindPendingReceipts(null, null, null)
                    .execute(populateConn);
            assertEquals(6, pending.size());

            int newReceiptId = Factories.persistence.createReceiptGateway().insert(
                    new ReceiptDto(
                            null,
                            6,
                            LocalDate.now(),
                            currentMonth.plusMonths(1),
                            25.0,
                            ReceiptStatus.GENERATED.name()
                    ),
                    populateConn
            );
            assertTrue(newReceiptId > 11);
        }
    }

    @Test
    void cobraEnElMesSiguienteLaInscripcionTardiaDeUnCursillo() throws Exception {
        int previousReceipt = insertReceipt(1, previousMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{2}, new double[]{25.0});

        List<PendingReceipt> pending = new FindPendingReceipts(null, null, null).execute(conn);
        PendingReceipt currentMember1 = pending.stream()
                .filter(item -> item.memberId() == 1
                        && YearMonth.from(item.valueDate()).equals(YearMonth.from(currentMonth)))
                .findFirst()
                .orElseThrow();

        assertEquals(2, currentMember1.courses().size());
        assertEquals(1, currentMember1.retroactiveCharges().size());
        assertEquals(1, currentMember1.retroactiveCharges().get(0).courseId());
        assertEquals(previousMonth, currentMember1.retroactiveCharges().get(0).originMonth());
        assertEquals(75.0, currentMember1.amount());
        assertEquals("AquaGym\nNatación\nNatación (cuota retroactiva "
                        + monthLabel(previousMonth) + ")",
                currentMember1.concept());
        assertEquals(previousReceipt, receiptId(1, previousMonth));

        List<PendingReceipt> currentMonthPending = new FindPendingReceipts(
                null, YearMonth.from(currentMonth), null).execute(conn);
        assertTrue(currentMonthPending.stream().anyMatch(item -> item.memberId() == 1
                && !item.retroactiveCharges().isEmpty()));

        int generated = new GenerateReceipts(List.of(
                new PendingReceiptKey(1, currentMonth))).execute(conn);
        assertEquals(1, generated);

        int currentReceipt = receiptId(1, currentMonth);
        assertEquals(75.0, doubleValue("SELECT amount FROM receipt WHERE id = ?", currentReceipt));
        assertEquals(2L, count("SELECT COUNT(*) FROM receipt_course WHERE receipt_id = ?", currentReceipt));
        assertEquals(50.0, doubleValue(
                "SELECT amount FROM receipt_course WHERE receipt_id = ? AND course_id = 1",
                currentReceipt));
        assertEquals(25.0, doubleValue(
                "SELECT amount FROM receipt_course WHERE receipt_id = ? AND course_id = 2",
                currentReceipt));
        assertEquals(1L, count("SELECT COUNT(*) FROM retroactive_fee WHERE receipt_id = ?", currentReceipt));
        assertEquals(previousMonth, dateValue(
                "SELECT origin_month FROM retroactive_fee WHERE receipt_id = ?", currentReceipt));
        assertEquals(currentMonth, dateValue(
                "SELECT charge_month FROM retroactive_fee WHERE receipt_id = ?", currentReceipt));

        List<PendingReceipt> after = new FindPendingReceipts(null, null, null).execute(conn);
        assertFalse(after.stream().anyMatch(item -> item.memberId() == 1
                && YearMonth.from(item.valueDate()).equals(YearMonth.from(currentMonth))));
    }

    @Test
    void mantieneLaCuotaRetroactivaAunqueElSocioCanceleTodosLosCursillos() throws Exception {
        insertReceipt(1, previousMonth, 25.0, ReceiptStatus.GENERATED,
                new int[]{2}, new double[]{25.0});
        sql("UPDATE inscriptions SET active = FALSE WHERE member_id = 1");

        List<PendingReceipt> pending = new FindPendingReceipts(null, null, null).execute(conn);
        PendingReceipt currentMember1 = pending.stream()
                .filter(item -> item.memberId() == 1
                        && YearMonth.from(item.valueDate()).equals(YearMonth.from(currentMonth)))
                .findFirst()
                .orElseThrow();

        assertTrue(currentMember1.courses().isEmpty());
        assertEquals(1, currentMember1.retroactiveCharges().size());
        assertEquals(25.0, currentMember1.amount());

        int generated = new GenerateReceipts(List.of(
                new PendingReceiptKey(1, currentMonth))).execute(conn);
        assertEquals(1, generated);

        int currentReceipt = receiptId(1, currentMonth);
        assertEquals(25.0, doubleValue("SELECT amount FROM receipt WHERE id = ?", currentReceipt));
        assertEquals(1L, count("SELECT COUNT(*) FROM receipt_course WHERE receipt_id = ?", currentReceipt));
        assertEquals(1L, count("SELECT COUNT(*) FROM retroactive_fee WHERE receipt_id = ?", currentReceipt));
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
                () -> new GenerateReceipts(List.of(
                        new PendingReceiptKey(2, nextMonth))).execute(conn));
        assertEquals(0L, count("SELECT COUNT(*) FROM receipt"));
    }

    @Test
    void laBajaDeUnCursilloEsLogicaYLaReinscripcionReactivaLaFila() throws Exception {
        var gateway = Factories.persistence.createInscriptionGateway();
        assertEquals(1, gateway.findByCourse(2, conn).stream()
                .filter(inscription -> inscription.memberId() == 2).count());

        new RemoveMemberFromCourse(2, 2).execute(conn);

        assertTrue(gateway.findByCourse(2, conn).stream()
                .noneMatch(inscription -> inscription.memberId() == 2));
        var inactive = gateway.findAllIncludingInactive(conn).stream()
                .filter(inscription -> inscription.memberId() == 2
                        && inscription.courseId() == 2
                        && inscription.inscriptionMonth().equals(currentMonth))
                .toList();
        assertEquals(1, inactive.size());
        assertFalse(inactive.get(0).active());

        new AddMemberToCourse(2, 2).execute(conn);

        var active = gateway.findByCourse(2, conn).stream()
                .filter(inscription -> inscription.memberId() == 2).toList();
        assertEquals(1, active.size());
        assertTrue(active.get(0).active());
        assertEquals(1L, count(
                "SELECT COUNT(*) FROM inscriptions "
                        + "WHERE member_id = ? AND course_id = ? AND inscription_month = ?",
                2, 2, currentMonth));
    }

    @Test
    void elConceptoDelReciboConservaLineasYElSepaUsaUnaSolaLinea() throws Exception {
        int receipt = insertReceipt(1, currentMonth, 75.0, ReceiptStatus.GENERATED,
                new int[]{1, 2}, new double[]{50.0, 25.0});
        Factories.persistence.createRetroactiveFeeGateway().insert(
                new RetroactiveFeeDto(
                        null, 1, 1, previousMonth, currentMonth, 25.0, receipt),
                conn);

        List<ReceiptView> views = new FindReceipts(null, null, null, null).execute(conn);
        ReceiptView view = views.stream()
                .filter(item -> item.id() == receipt)
                .findFirst()
                .orElseThrow();
        assertTrue(view.concept().contains("\n"));
        assertTrue(view.concept().contains("cuota retroactiva"));

        BatchDetails details = new CreateReceiptBatch(List.of(receipt)).execute(conn);
        String fileName = details.fileNames().stream().findFirst().orElseThrow();
        String xml = Files.readString(exportDirectory.resolve(fileName));
        String remittance = extractElement(xml, "Ustrd");
        assertFalse(remittance.contains("\n"));
        assertTrue(remittance.contains(" | "));
        assertTrue(remittance.contains("cuota retroactiva"));
    }

    private List<PendingReceiptKey> pendingKeys() throws SQLException {
        return new FindPendingReceipts(null, null, null).execute(conn).stream()
                .map(pending -> new PendingReceiptKey(
                        pending.memberId(), pending.valueDate()))
                .toList();
    }

    private String monthLabel(LocalDate month) {
        return month.format(java.time.format.DateTimeFormatter.ofPattern("MM/yyyy"));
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
                              ReceiptStatus status, int[] courseIds, double[] courseAmounts)
            throws SQLException {
        int receiptId = Factories.persistence.createReceiptGateway().insert(
                new ReceiptDto(
                        null,
                        memberId,
                        LocalDate.now(),
                        valueDate,
                        amount,
                        status.name()
                ),
                conn
        );
        for (int i = 0; i < courseIds.length; i++) {
            Factories.persistence.createReceiptCourseGateway().insert(
                    new ReceiptCourseDto(null, receiptId, courseIds[i], courseAmounts[i]), conn);
        }
        return receiptId;
    }

    private int receiptId(int memberId, LocalDate valueDate) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT id FROM receipt WHERE member_id = ? AND value_date = ?")) {
            statement.setInt(1, memberId);
            statement.setObject(2, valueDate);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private String fileNameForReceipt(int receiptId) throws SQLException {
        return stringValue("SELECT file_name FROM bank_files WHERE receipt_id = ?", receiptId);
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
        try (PreparedStatement statement = conn.prepareStatement(query)) {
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
