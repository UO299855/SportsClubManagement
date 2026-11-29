package ips.clubmanagement.model.service.rental;

import ips.clubmanagement.model.BusinessException;

public final class ExternalCustomerValidator {

    private ExternalCustomerValidator() {
    }

    public static void validate(String legalName, String taxId, String contactEmail, String contactPhone) {
        require(legalName, "El nombre del tercero es obligatorio.",
                150, "El nombre del tercero no puede superar los 150 caracteres.");
        require(taxId, "El CIF del tercero es obligatorio.",
                30, "El CIF del tercero no puede superar los 30 caracteres.");
        require(contactEmail, "El email de contacto es obligatorio.",
                150, "El email de contacto no puede superar los 150 caracteres.");
        require(contactPhone, "El teléfono de contacto es obligatorio.",
                30, "El teléfono de contacto no puede superar los 30 caracteres.");

        String normalizedTaxId = taxId.trim();
        if (!normalizedTaxId.matches("^[A-Za-z0-9\\-]{5,30}$")) {
            throw new BusinessException("El CIF del tercero no es válido.");
        }
        if (!contactEmail.trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new BusinessException("El email de contacto no es válido.");
        }
        if (!contactPhone.trim().matches("^[0-9+()\\-\\s]{6,30}$")) {
            throw new BusinessException("El teléfono de contacto no es válido.");
        }
    }

    private static void require(String value, String requiredMessage, int maxLength, String lengthMessage) {
        if (value == null || value.isBlank()) {
            throw new BusinessException(requiredMessage);
        }
        if (value.trim().length() > maxLength) {
            throw new BusinessException(lengthMessage);
        }
    }
}
