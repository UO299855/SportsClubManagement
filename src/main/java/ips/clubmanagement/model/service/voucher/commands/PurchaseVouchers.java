package ips.clubmanagement.model.service.voucher.commands;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.voucher.VoucherService.PurchaseResult;

public class PurchaseVouchers implements Command<PurchaseResult> {

    private final int memberId;
    private final Map<Integer, Integer> quantities;

    private final MemberGateway members =
            Factories.persistence.createMemberGateway();

    private final VoucherTypeGateway voucherTypes =
            Factories.persistence.createVoucherTypeGateway();

    private final VoucherPurchaseGateway purchases =
            Factories.persistence.createVoucherPurchaseGateway();

    private final VoucherGateway vouchers =
            Factories.persistence.createVoucherGateway();

    private record PurchaseLine(
            int voucherTypeId,
            int quantity,
            BigDecimal unitPrice
    ) {
    }

    public PurchaseVouchers(
            int memberId,
            Map<Integer, Integer> quantities) {

        checkParams(memberId, quantities);

        this.memberId = memberId;
        this.quantities = new LinkedHashMap<>(quantities);
    }

    @Override
    public PurchaseResult execute(Connection conn)
            throws PersistenceException {

        // 1. Buscar al socio
        var member = members.findById(memberId, conn)
                .orElseThrow(() ->
                        new BusinessException(
                                "El socio no existe"));

        // 2. Calcular el descuento por sus condiciones
        int memberDiscount = calculateMemberDiscount(
                member.birthDate(),
                member.largeFamily()
        );

        // 3. Recuperar los tipos de bono y calcular subtotal
        List<PurchaseLine> lines = new ArrayList<>();

        BigDecimal subtotal = BigDecimal.ZERO;
        long totalQuantity = 0;

        for (var entry : quantities.entrySet()) {

            int voucherTypeId = entry.getKey();
            int quantity = entry.getValue();

            var voucherType = voucherTypes.findById(
                    voucherTypeId, conn
            ).orElseThrow(() ->
                    new BusinessException(
                            "El tipo de bono no existe: "
                                    + voucherTypeId));

            BigDecimal unitPrice = voucherType.price();

            if (unitPrice == null || unitPrice.signum() < 0) {
                throw new BusinessException(
                        "El tipo de bono tiene un precio no válido");
            }

            lines.add(new PurchaseLine(
                    voucherTypeId,
                    quantity,
                    unitPrice
            ));

            BigDecimal lineTotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            subtotal = subtotal.add(lineTotal);
            totalQuantity += quantity;
        }

        // 4. Calcular el descuento por cantidad
        int quantityDiscount =
                calculateQuantityDiscount(totalQuantity);

        // 5. Sumar los descuentos, no aplicarlos sucesivamente
        int totalDiscount = quantityDiscount + memberDiscount;

        // 6. Calcular el importe final
        subtotal = subtotal.setScale(
                2, RoundingMode.HALF_UP
        );

        BigDecimal totalPaid = subtotal
                .multiply(
                        BigDecimal.valueOf(100 - totalDiscount)
                )
                .divide(
                        BigDecimal.valueOf(100),
                        2,
                        RoundingMode.HALF_UP
                );

        // 7. Registrar la compra
        int purchaseId = purchases.add(
                memberId,
                subtotal,
                BigDecimal.valueOf(quantityDiscount),
                BigDecimal.valueOf(memberDiscount),
                totalPaid,
                conn
        );

        // 8. Registrar cada bono individual
        for (PurchaseLine line : lines) {

            for (int i = 0; i < line.quantity(); i++) {

                vouchers.add(
                        purchaseId,
                        line.voucherTypeId(),
                        line.unitPrice(),
                        conn
                );
            }
        }

        // 9. Devolver el resultado de la compra
        return new PurchaseResult(
                purchaseId,
                totalQuantity,
                subtotal,
                BigDecimal.valueOf(quantityDiscount),
                BigDecimal.valueOf(memberDiscount),
                totalPaid
        );
    }

    private void checkParams(
            int memberId,
            Map<Integer, Integer> quantities) {

        if (memberId <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del socio no es válido");
        }

        if (quantities == null || quantities.isEmpty()) {
            throw new IllegalArgumentException(
                    "La compra debe contener al menos un bono");
        }

        for (var entry : quantities.entrySet()) {

            Integer voucherTypeId = entry.getKey();
            Integer quantity = entry.getValue();

            if (voucherTypeId == null || voucherTypeId <= 0) {
                throw new IllegalArgumentException(
                        "El tipo de bono no es válido");
            }

            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException(
                        "La cantidad de bonos debe ser positiva");
            }
        }
    }

    private int calculateQuantityDiscount(long quantity) {

        if (quantity >= 4) {
            return 30;
        }

        if (quantity == 3) {
            return 25;
        }

        if (quantity == 2) {
            return 20;
        }

        return 0;
    }

    private int calculateMemberDiscount(
            LocalDate birthDate,
            Boolean largeFamily) {

        if (birthDate == null) {
            throw new BusinessException(
                    "El socio no tiene fecha de nacimiento");
        }

        LocalDate today = LocalDate.now();

        if (birthDate.isAfter(today)) {
            throw new BusinessException(
                    "La fecha de nacimiento no es válida");
        }

        int age = Period.between(
                birthDate,
                today
        ).getYears();

        int discount = 0;

        // Menor de edad: +5%
        if (age < 18) {
            discount += 5;
        }

        // Mayor de 65 años: +5%
        if (age > 65) {
            discount += 5;
        }

        // Familia numerosa: +5%
        if (Boolean.TRUE.equals(largeFamily)) {
            discount += 5;
        }

        return discount;
    }
}
