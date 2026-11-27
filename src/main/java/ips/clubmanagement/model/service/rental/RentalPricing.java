package ips.clubmanagement.model.service.rental;

import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Properties;

/**
 * Precios del alquiler de instalaciones a terceros.
 */
public final class RentalPricing {

    public static final String DAILY_PRICE_PROPERTY = "rental.dailyPrice";
    public static final String DEPOSIT_PROPERTY = "rental.deposit";
    public static final String SINGLE_USE_PRICE_PROPERTY = "rental.singleUsePrice";

    /**
     * Cada participante afectado recibe dos usos de bono como compensación.
     */
    public static final int COMPENSATION_USES_PER_PARTICIPANT = 2;

    private static final Properties BUSINESS = PropertiesUtil.loadFromFile(
            "src/main/resources/business/business.properties");

    private RentalPricing() {
    }

    public static BigDecimal dailyPrice() {
        return value(DAILY_PRICE_PROPERTY, "precio diario del alquiler");
    }

    public static BigDecimal deposit() {
        return value(DEPOSIT_PROPERTY, "importe de la fianza");
    }

    public static BigDecimal singleUsePrice() {
        return value(SINGLE_USE_PRICE_PROPERTY, "precio por uso único");
    }

    private static BigDecimal value(String key, String label) {
        String configured = System.getProperty(key);
        if (configured == null || configured.isBlank()) {
            configured = BUSINESS.getProperty(key);
        }
        if (configured == null || configured.isBlank()) {
            throw new BusinessException("No se ha configurado el " + label + ".");
        }
        try {
            BigDecimal value = new BigDecimal(configured.trim());
            if (value.signum() < 0) {
                throw new NumberFormatException("negative");
            }
            return value.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException exception) {
            throw new BusinessException("El " + label + " no es válido.");
        }
    }
}
