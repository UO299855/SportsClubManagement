package ips.clubmanagement.model.entity;

/**
 * Motivos simulados de devolución de un recibo por parte del banco.
 * Los códigos son orientativos y siguen la nomenclatura SEPA.
 */
public enum ReturnReason {
    ACCOUNT_INCORRECT("AC01", "Cuenta bancaria incorrecta"),
    INSUFFICIENT_FUNDS("AM04", "Saldo insuficiente"),
    RETURNED_BY_USER("MS02", "Devuelto por el usuario"),
    ACCOUNT_CLOSED("AC04", "Cuenta cerrada"),
    MANDATE_CANCELLED("MD01", "Mandato cancelado");

    private final String code;
    private final String description;

    ReturnReason(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String code() {
        return code;
    }

    public String description() {
        return description;
    }

    @Override
    public String toString() {
        return description;
    }
}
