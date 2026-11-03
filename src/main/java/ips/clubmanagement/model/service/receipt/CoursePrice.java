package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.db.util.PropertiesUtil;
import ips.clubmanagement.model.BusinessException;

import java.util.Properties;

public final class CoursePrice {

    private static final Properties BUSINESS = PropertiesUtil.loadFromFile(
            "src/main/resources/business/business.properties");

    private CoursePrice() {
    }

    public static double value() {
        String price = BUSINESS.getProperty("coursePrice");
        if (price == null) {
            throw new BusinessException("No se ha configurado el precio de los cursillos.");
        }
        try {
            return Double.parseDouble(price.trim());
        } catch (NumberFormatException exception) {
            throw new BusinessException("El precio de los cursillos no es válido.");
        }
    }
}
