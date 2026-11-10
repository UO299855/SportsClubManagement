package ips.clubmanagement.voucher;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.h2.tools.RunScript;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.voucher.VoucherService.PurchaseResult;
import ips.clubmanagement.model.service.voucher.commands.PurchaseVouchers;
import ips.clubmanagement.model.service.voucher.commands.PreviewVoucherPurchase;

/**
 * HU 35924 - Comprar bonos.
 *
 * Cada test utiliza una base H2 independiente.
 *
 * Escenarios:
 * - Descuentos por cantidad.
 * - Descuentos por condiciones del socio.
 * - Compatibilidad y suma de descuentos.
 * - Compra de distintos tipos de bonos.
 * - Persistencia de compras y bonos individuales.
 * - Validaciones de entrada y existencia.
 * - Rollback de las inserciones ante un fallo.
 */
class TestHU35924CompraBonos {

    private Connection conn;

    private int adultId;
    private int minorLargeFamilyId;
    private int seniorId;
    private int exactly65Id;

    private int poolId;
    private int gymId;

    @BeforeEach
    void setUp() throws Exception {

        // Cada test utiliza una BD distinta en memoria.
        String url = "jdbc:h2:mem:vouchers_"
                + UUID.randomUUID()
                + ";MODE=MySQL";

        conn = DriverManager.getConnection(url);

        // Crear las tablas del proyecto.
        try (var reader = Files.newBufferedReader(
                Path.of(
                        "src/main/resources/sqlScripts/reset.sql"
                ))) {

            RunScript.execute(conn, reader);
        }

        LocalDate today = LocalDate.now();

        // Adulto sin descuentos por condiciones.
        adultId = insertMember(
                "Socio adulto",
                today.minusYears(30),
                false
        );

        // Menor de edad y familia numerosa (+10%).
        minorLargeFamilyId = insertMember(
                "Socio menor",
                today.minusYears(16),
                true
        );

        // Mayor de 65 años (+5%).
        seniorId = insertMember(
                "Socio mayor",
                today.minusYears(66),
                false
        );

        // Socio de exactamente 65 años.
        exactly65Id = insertMember(
                "Socio de 65 años",
                today.minusYears(65),
                false
        );

        // Tipos de bono con precios de prueba.
        poolId = insertVoucherType(
                "Bono piscina", "POOL",
                new BigDecimal("20.00"), 5
        );

        gymId = insertVoucherType(
                "Bono gimnasio", "GYM",
                new BigDecimal("30.00"), 10
        );

        // A partir de aquí, la compra es transaccional.
        conn.setAutoCommit(false);
    }

    @AfterEach
    void tearDown() throws Exception {

        if (conn != null && !conn.isClosed()) {
            conn.rollback();
            conn.close();
        }
    }

    // ==========================================
    // DESCUENTOS POR CANTIDAD
    // ==========================================

    /**
     * GIVEN: socio adulto sin condiciones especiales.
     * WHEN: compra entre 1 y 5 bonos.
     * THEN: recibe el descuento correspondiente.
     *
     * 1 bono  ->  0%
     * 2 bonos -> 20%
     * 3 bonos -> 25%
     * 4 bonos -> 30%
     * 5 bonos -> 30%
     */
    @ParameterizedTest
    @CsvSource({
            "1, 0, 20.00",
            "2, 20, 32.00",
            "3, 25, 45.00",
            "4, 30, 56.00",
            "5, 30, 70.00"
    })
    void quantityDiscountIsCorrect(
            int quantity,
            int expectedDiscount,
            String expectedTotal) throws Exception {

        PurchaseResult result = purchase(
                adultId,
                Map.of(poolId, quantity)
        );

        assertEquals(
                BigDecimal.valueOf(expectedDiscount),
                result.quantityDiscountPct()
        );

        assertEquals(
                new BigDecimal(expectedTotal),
                result.totalPaid()
        );

        assertEquals(quantity, result.quantity());

        // Se guarda una compra y tantos bonos
        // individuales como se hayan solicitado.
        assertEquals(1, countPurchases());
        assertEquals(quantity, countVouchers());
    }

    // ==========================================
    // DESCUENTOS DEL SOCIO
    // ==========================================

    /**
     * GIVEN: socio menor de edad y familia numerosa.
     * WHEN: compra un bono.
     * THEN: recibe el 10% de descuento.
     */
    @Test
    void minorAndLargeFamilyGetTenPercent()
            throws Exception {

        PurchaseResult result = purchase(
                minorLargeFamilyId,
                Map.of(poolId, 1)
        );

        assertEquals(
                new BigDecimal("10"),
                result.memberDiscountPct()
        );

        assertEquals(
                new BigDecimal("18.00"),
                result.totalPaid()
        );
    }

    /**
     * GIVEN: socio mayor de 65 años.
     * WHEN: compra un bono.
     * THEN: recibe el 5% de descuento.
     */
    @Test
    void seniorGetsFivePercent() throws Exception {

        PurchaseResult result = purchase(
                seniorId,
                Map.of(poolId, 1)
        );

        assertEquals(
                new BigDecimal("5"),
                result.memberDiscountPct()
        );

        assertEquals(
                new BigDecimal("19.00"),
                result.totalPaid()
        );
    }

    /**
     * GIVEN: socio de exactamente 65 años.
     * WHEN: compra un bono.
     * THEN: no recibe descuento por edad,
     * porque la regla dice "mayor de 65".
     */
    @Test
    void exactly65DoesNotGetAgeDiscount()
            throws Exception {

        PurchaseResult result = purchase(
                exactly65Id,
                Map.of(poolId, 1)
        );

        assertEquals(
                BigDecimal.ZERO,
                result.memberDiscountPct()
        );

        assertEquals(
                new BigDecimal("20.00"),
                result.totalPaid()
        );
    }

    // ==========================================
    // DESCUENTOS ACUMULADOS
    // ==========================================

    /**
     * GIVEN: socio menor y de familia numerosa.
     * WHEN: compra 3 bonos:
     *       - 2 de piscina a 20 euros
     *       - 1 de gimnasio a 30 euros
     *
     * THEN:
     *       Subtotal: 70 euros
     *       Cantidad: 25%
     *       Condiciones: 10%
     *       Descuento total: 35%
     *       Total pagado: 45.50 euros
     */
    @Test
    void differentTypesAndDiscountsAreAccumulated()
            throws Exception {

        Map<Integer, Integer> quantities = Map.of(
                poolId, 2,
                gymId, 1
        );

        PurchaseResult result = purchase(
                minorLargeFamilyId,
                quantities
        );

        assertEquals(
                new BigDecimal("70.00"),
                result.subtotal()
        );

        assertEquals(
                new BigDecimal("25"),
                result.quantityDiscountPct()
        );

        assertEquals(
                new BigDecimal("10"),
                result.memberDiscountPct()
        );

        assertEquals(
                new BigDecimal("35"),
                result.totalDiscountPct()
        );

        assertEquals(
                new BigDecimal("45.50"),
                result.totalPaid()
        );

        assertEquals(3, result.quantity());
    }

    // ==========================================
    // PERSISTENCIA JDBC
    // ==========================================

    /**
     * GIVEN: compra de 2 bonos de piscina
     *        y 1 de gimnasio.
     * WHEN: se registra la compra.
     * THEN:
     *       - Hay una compra.
     *       - Hay tres bonos individuales.
     *       - Todos están asociados a la compra.
     *       - Se conservan los precios originales.
     */
    @Test
    void purchaseAndIndividualVouchersArePersisted()
            throws Exception {

        PurchaseResult result = purchase(
                adultId,
                Map.of(poolId, 2, gymId, 1)
        );

        conn.commit();

        var purchase = Factories.persistence
                .createVoucherPurchaseGateway()
                .findById(result.purchaseId(), conn)
                .orElseThrow();

        assertEquals(adultId, purchase.memberId());

        assertEquals(
                new BigDecimal("70.00"),
                purchase.subtotal()
        );

        assertEquals(
                new BigDecimal("25.00"),
                purchase.quantityDiscountPct()
        );

        assertEquals(
                new BigDecimal("52.50"),
                purchase.totalPaid()
        );

        var vouchers = Factories.persistence
                .createVoucherGateway()
                .findByPurchaseId(
                        result.purchaseId(),
                        conn
                );

        assertEquals(3, vouchers.size());

        assertTrue(vouchers.stream().allMatch(
                v -> v.purchaseId() == result.purchaseId()
        ));

        assertEquals(
                2,
                vouchers.stream()
                        .filter(v ->
                                v.voucherTypeId() == poolId)
                        .count()
        );

        assertEquals(
                1,
                vouchers.stream()
                        .filter(v ->
                                v.voucherTypeId() == gymId)
                        .count()
        );

        assertTrue(vouchers.stream()
                .filter(v -> v.voucherTypeId() == poolId)
                .allMatch(v ->
                        v.unitPrice().compareTo(
                                new BigDecimal("20.00")
                        ) == 0));
    }

    // ==========================================
    // VALIDACIONES
    // ==========================================

    /**
     * GIVEN: parámetros incorrectos.
     * WHEN: se intenta crear una compra.
     * THEN: se lanza IllegalArgumentException.
     */
    @Test
    void invalidParametersAreRejected() throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> new PurchaseVouchers(
                        0,
                        Map.of(poolId, 1)
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new PurchaseVouchers(
                        adultId,
                        null
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new PurchaseVouchers(
                        adultId,
                        Map.of()
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new PurchaseVouchers(
                        adultId,
                        Map.of(poolId, 0)
                )
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> new PurchaseVouchers(
                        adultId,
                        Map.of(poolId, -2)
                )
        );

        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }

    /**
     * GIVEN: un socio inexistente.
     * WHEN: intenta comprar bonos.
     * THEN: no se registra ninguna compra.
     */
    @Test
    void nonexistentMemberIsRejected() throws Exception {

        assertThrows(
                BusinessException.class,
                () -> purchase(
                        99999,
                        Map.of(poolId, 1)
                )
        );

        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }

    /**
     * GIVEN: un tipo de bono inexistente.
     * WHEN: se intenta comprar.
     * THEN: no se registra la compra.
     */
    @Test
    void nonexistentVoucherTypeIsRejected()
            throws Exception {

        assertThrows(
                BusinessException.class,
                () -> purchase(
                        adultId,
                        Map.of(99999, 1)
                )
        );

        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }

    // ==========================================
    // TRANSACCIONES
    // ==========================================

    /**
     * GIVEN: compra de piscina y gimnasio,
     *        y una restricción de BD que impide
     *        guardar el bono de gimnasio.
     *
     * WHEN: falla la inserción del segundo bono.
     *
     * THEN: después del rollback no queda
     *       ni la compra ni el primer bono.
     */
    @Test
    void failedVoucherInsertionCanBeRolledBack()
            throws Exception {

        // Restricción exclusiva del test.
        try (Statement st = conn.createStatement()) {

            st.execute(
                    "ALTER TABLE voucher "
                            + "ADD CONSTRAINT reject_gym "
                            + "CHECK (voucher_type_id <> "
                            + gymId + ")"
            );
        }

        // LinkedHashMap garantiza el orden:
        // primero piscina y después gimnasio.
        Map<Integer, Integer> quantities =
                new LinkedHashMap<>();

        quantities.put(poolId, 1);
        quantities.put(gymId, 1);

        assertThrows(
                PersistenceException.class,
                () -> purchase(adultId, quantities)
        );

        // Simulamos el rollback que hace
        // CommandExecutor al recibir la excepción.
        conn.rollback();

        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }


    // ==========================================
    // PREVIEW AND AGE BOUNDARIES
    // ==========================================

    @Test
    void previewShowsDiscountsWithoutCreatingARealPurchase() throws Exception {
        var preview = new PreviewVoucherPurchase(
                minorLargeFamilyId, Map.of(poolId, 2, gymId, 1)).execute(conn);

        assertEquals(new BigDecimal("70.00"), preview.subtotal());
        assertEquals(new BigDecimal("25"), preview.quantityDiscountPct());
        assertEquals(new BigDecimal("10"), preview.memberDiscountPct());
        assertEquals(new BigDecimal("45.50"), preview.totalPaid());
        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }

    @Test
    void memberExactlyEighteenHasNoMinorDiscount() throws Exception {
        int member = insertMember("Exactly 18", LocalDate.now().minusYears(18), false);
        var result = purchase(member, Map.of(poolId, 1));
        assertEquals(BigDecimal.ZERO, result.memberDiscountPct());
        assertEquals(new BigDecimal("20.00"), result.totalPaid());
    }

    @Test
    void memberWhoTurnsEighteenTomorrowStillGetsMinorDiscount() throws Exception {
        int member = insertMember("Almost 18",
                LocalDate.now().minusYears(18).plusDays(1), false);
        var result = purchase(member, Map.of(poolId, 1));
        assertEquals(new BigDecimal("5"), result.memberDiscountPct());
        assertEquals(new BigDecimal("19.00"), result.totalPaid());
    }

    @Test
    void olderThanSixtyFiveAndLargeFamilyAccumulateTenPercent() throws Exception {
        int member = insertMember("Senior large family",
                LocalDate.now().minusYears(70), true);
        var result = purchase(member, Map.of(poolId, 1));
        assertEquals(new BigDecimal("10"), result.memberDiscountPct());
        assertEquals(new BigDecimal("18.00"), result.totalPaid());
    }

    @Test
    void discountsAreAddedAndThenAppliedToTheOriginalSubtotal() throws Exception {
        var result = purchase(minorLargeFamilyId, Map.of(poolId, 4));
        assertEquals(new BigDecimal("80.00"), result.subtotal());
        assertEquals(new BigDecimal("30"), result.quantityDiscountPct());
        assertEquals(new BigDecimal("10"), result.memberDiscountPct());
        assertEquals(new BigDecimal("40"), result.totalDiscountPct());
        assertEquals(new BigDecimal("48.00"), result.totalPaid());
        assertEquals(4, countVouchers());
    }

    @Test
    void futureBirthDateIsRejectedWithoutInsertingAnything() throws Exception {
        int member = insertMember("Future birth",
                LocalDate.now().plusDays(1), false);
        assertThrows(BusinessException.class,
                () -> purchase(member, Map.of(poolId, 1)));
        assertEquals(0, countPurchases());
        assertEquals(0, countVouchers());
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private PurchaseResult purchase(
            int memberId,
            Map<Integer, Integer> quantities)
            throws PersistenceException {

        return new PurchaseVouchers(
                memberId,
                quantities
        ).execute(conn);
    }

    private int insertMember(
            String name,
            LocalDate birthDate,
            boolean largeFamily) throws Exception {

            String sql = """
            INSERT INTO club_member
                (name, birth_date, large_family)
            VALUES (?, ?, ?)
            """;

        try (PreparedStatement ps =
                     conn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setDate(2, Date.valueOf(birthDate));
            ps.setBoolean(3, largeFamily);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }


    private int insertVoucherType(
            String name,
            String facilityType,
            BigDecimal price,
            int includedUses) throws Exception {

        String sql = """
            INSERT INTO voucher_type
                (name, facility_type, price, included_uses)
            VALUES (?, ?, ?, ?)
            """;

        try (PreparedStatement ps =
                     conn.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, name);
            ps.setString(2, facilityType);
            ps.setBigDecimal(3, price);
            ps.setInt(4, includedUses);

            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                assertTrue(rs.next());
                return rs.getInt(1);
            }
        }
    }


    private int countPurchases() throws Exception {

        return count(
                "SELECT COUNT(*) FROM voucher_purchase"
        );
    }

    private int countVouchers() throws Exception {

        return count(
                "SELECT COUNT(*) FROM voucher"
        );
    }

    private int count(String sql) throws Exception {

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            assertTrue(rs.next());

            return rs.getInt(1);
        }
    }
}
