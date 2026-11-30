package ips.clubmanagement.ui.admin.rental;

import ips.clubmanagement.model.entity.rental.DepositStatus;
import ips.clubmanagement.model.entity.rental.FacilityRental;
import ips.clubmanagement.model.entity.rental.InspectionResult;
import ips.clubmanagement.model.entity.rental.RentalCancellationReason;
import ips.clubmanagement.model.entity.rental.RentalStatus;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class RentalFormat {

    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final NumberFormat CURRENCY = NumberFormat.getCurrencyInstance(LOCALE);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private RentalFormat() {
    }

    static String money(BigDecimal value) {
        return value == null ? "-" : CURRENCY.format(value);
    }

    static String date(LocalDateTime value) {
        return value == null ? "-" : DATE.format(value);
    }

    static String status(RentalStatus value) {
        return value == null ? "-" : value.label;
    }

    static String deposit(DepositStatus value) {
        return value == null ? "-" : value.label;
    }

    static String deposit(FacilityRental rental) {
        if (rental.depositStatus() == DepositStatus.CHARGED && rental.refundRequestedAt() != null) {
            return rental.refundApprovedAt() == null ? "Pendiente de devolución" : "Devuelta";
        }
        if (rental.depositStatus() == DepositStatus.CHARGED && rental.inspectionResult() == InspectionResult.BAD) {
            return "Retenida";
        }
        return deposit(rental.depositStatus());
    }

    static String inspection(InspectionResult value) {
        return value == null ? "-" : value.label;
    }

    static String cancellation(RentalCancellationReason value) {
        return value == null ? "-" : value.label;
    }
}
