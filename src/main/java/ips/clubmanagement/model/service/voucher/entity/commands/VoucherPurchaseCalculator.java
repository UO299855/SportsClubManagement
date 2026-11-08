package ips.clubmanagement.model.service.voucher.entity.commands;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.voucher.entity.VoucherService.PurchasePreview;

final class VoucherPurchaseCalculator {

    record PurchaseLine(
            int voucherTypeId,
            int quantity,
            BigDecimal unitPrice
    ) {}

    record PurchasePlan(
            List<PurchaseLine> lines,
            PurchasePreview preview
    ) {}

    private VoucherPurchaseCalculator() {
    }

    static void checkParams(
            int memberId,
            Map<Integer, Integer> quantities) {

        if (memberId <= 0) {
            throw new IllegalArgumentException(
                    "Identificador de socio no válido");
        }

        if (quantities == null || quantities.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar al menos un bono");
        }

        for (var entry : quantities.entrySet()) {

            Integer typeId = entry.getKey();
            Integer quantity = entry.getValue();

            if (typeId == null || typeId <= 0) {
                throw new IllegalArgumentException(
                        "Tipo de bono no válido");
            }

            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException(
                        "La cantidad debe ser positiva");
            }
        }
    }

    static PurchasePlan prepare(
            int memberId,
            Map<Integer, Integer> quantities,
            Connection conn) throws PersistenceException {

        checkParams(memberId, quantities);

        var memberGateway =
                Factories.persistence.createMemberGateway();

        var typeGateway =
                Factories.persistence.createVoucherTypeGateway();

        // Comprobar que el socio existe
        var member = memberGateway.findById(memberId, conn)
                .orElseThrow(() ->
                        new BusinessException(
                                "El socio no existe"));

        int memberDiscount = calculateMemberDiscount(
                member.birthDate(),
                member.largeFamily()
        );

        BigDecimal subtotal = BigDecimal.ZERO;
        long totalQuantity = 0;

        List<PurchaseLine> lines = new ArrayList<>();

        // Una consulta sencilla por tipo de bono
        for (var entry : quantities.entrySet()) {

            int typeId = entry.getKey();
            int quantity = entry.getValue();

            var type = typeGateway.findById(typeId, conn)
                    .orElseThrow(() ->
                            new BusinessException(
                                    "No existe el tipo de bono: "
                                            + typeId));

            BigDecimal price = type.price();

            if (price == null || price.signum() < 0) {
                throw new BusinessException(
                        "Precio del bono no válido");
            }

            // Cada tipo de bono debe tener usos configurados
            if (type.includedUses() == null
                    || type.includedUses() <= 0) {
                throw new BusinessException(
                        "El bono debe tener un número de usos válido");
            }

            lines.add(new PurchaseLine(
                    typeId,
                    quantity,
                    price
            ));

            subtotal = subtotal.add(
                    price.multiply(
                            BigDecimal.valueOf(quantity)
                    )
            );

            totalQuantity += quantity;
        }

        // Los descuentos se suman, no se multiplican
        int quantityDiscount =
                calculateQuantityDiscount(totalQuantity);

        int totalDiscount =
                quantityDiscount + memberDiscount;

        subtotal = subtotal.setScale(
                2, RoundingMode.HALF_UP
        );

        BigDecimal finalAmount = subtotal
                .multiply(
                        BigDecimal.valueOf(100 - totalDiscount)
                )
                .divide(
                        BigDecimal.valueOf(100),
                        2,
                        RoundingMode.HALF_UP
                );

        PurchasePreview preview = new PurchasePreview(
                totalQuantity,
                subtotal,
                BigDecimal.valueOf(quantityDiscount),
                BigDecimal.valueOf(memberDiscount),
                finalAmount
        );

        return new PurchasePlan(
                List.copyOf(lines),
                preview
        );
    }

    private static int calculateQuantityDiscount(
            long quantity) {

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

    private static int calculateMemberDiscount(
            LocalDate birthDate,
            Boolean largeFamily) {

        if (birthDate == null) {
            throw new BusinessException(
                    "El socio no tiene fecha de nacimiento");
        }

        LocalDate today = LocalDate.now();

        if (birthDate.isAfter(today)) {
            throw new BusinessException(
                    "Fecha de nacimiento no válida");
        }

        int age = Period.between(
                birthDate, today
        ).getYears();

        int discount = 0;

        if (age < 18) {
            discount += 5;
        }

        if (age > 65) {
            discount += 5;
        }

        if (Boolean.TRUE.equals(largeFamily)) {
            discount += 5;
        }

        return discount;
    }
}
