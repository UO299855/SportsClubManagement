package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;
import java.util.Properties;

/**
 * Calcula el recargo que se aplica al reemitir un recibo devuelto.
 *
 * <p>El porcentaje se configura con {@code receipt.reissue.surcharge}. El
 * recargo se calcula sobre el importe actual del recibo, que ya incluye los
 * recargos de reemisiones anteriores. De esta forma los recargos sucesivos se
 * acumulan.</p>
 */
public final class ReissueSurcharge {

    public static final String PROPERTY = "receipt.reissue.surcharge";
    private static final double DEFAULT_RATE = 0.15;
    private static final Locale LOCALE = Locale.forLanguageTag("es-ES");
    private static final Properties BUSINESS = PropertiesUtil.loadFromFile(
            "src/main/resources/business/business.properties");

    private ReissueSurcharge() {
    }

    public static double rate() {
        String override = System.getProperty(PROPERTY);
        String configured = override != null && !override.isBlank()
                ? override
                : BUSINESS.getProperty(PROPERTY);
        if (configured == null || configured.isBlank()) {
            return DEFAULT_RATE;
        }

        try {
            double value = Double.parseDouble(configured.trim());
            if (value < 0 || value > 1) {
                throw new BusinessException(
                        "El recargo por devolución debe estar entre 0 y 1.");
            }
            return value;
        } catch (NumberFormatException exception) {
            throw new BusinessException("El recargo por devolución no es válido.");
        }
    }

    public static double apply(double amount) {
        BigDecimal current = BigDecimal.valueOf(amount);
        BigDecimal factor = BigDecimal.ONE.add(BigDecimal.valueOf(rate()));
        return current.multiply(factor)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static double round(double amount) {
        return BigDecimal.valueOf(amount)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public static String percentageLabel() {
        return BigDecimal.valueOf(rate())
                .multiply(BigDecimal.valueOf(100))
                .stripTrailingZeros()
                .toPlainString()
                .replace('.', ',') + "%";
    }

    public static String conceptLine(double surcharge) {
        NumberFormat currency = NumberFormat.getCurrencyInstance(LOCALE);
        String formatted = currency.format(round(surcharge))
                .replace('\u00A0', ' ')
                .replace('\u202F', ' ');
        return "Recargo por devolución (" + percentageLabel() + "): " + formatted;
    }
}
