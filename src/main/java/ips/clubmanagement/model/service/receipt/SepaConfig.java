package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.BusinessException;

import java.nio.file.Path;
import java.util.Properties;

/**
 * Configuración del acreedor SEPA y del directorio donde se generan los ficheros.
 */
public final class SepaConfig {

    private static final Properties BUSINESS = PropertiesUtil.loadFromFile(
            "src/main/resources/business/business.properties");

    private SepaConfig() {
    }

    public static String creditorName() {
        return required("sepa.creditor.name");
    }

    public static String creditorIban() {
        return required("sepa.creditor.iban");
    }

    public static String creditorBic() {
        return required("sepa.creditor.bic");
    }

    public static String creditorIdentifier() {
        return required("sepa.creditor.identifier");
    }

    public static Path exportDirectory() {
        String override = System.getProperty("sepa.export.dir");
        String directory = override != null && !override.isBlank()
                ? override
                : BUSINESS.getProperty("sepa.export.directory", "exports");
        return Path.of(directory.trim());
    }

    private static String required(String key) {
        String value = BUSINESS.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new BusinessException("No se ha configurado el dato SEPA '" + key + "'.");
        }
        return value.trim();
    }
}
