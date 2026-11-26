package ips.clubmanagement.ui.auditor.income;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class IncomeFormats {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_TIME_SECONDS = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Locale SPAIN = Locale.forLanguageTag("es-ES");

    private IncomeFormats() {
    }

    static String dateTime(LocalDateTime value) {
        return value.format(DATE_TIME);
    }

    static String dateTimeWithSeconds(LocalDateTime value) {
        return value.format(DATE_TIME_SECONDS);
    }

    static String money(BigDecimal value) {
        return NumberFormat.getCurrencyInstance(SPAIN).format(value);
    }
}