package ips.clubmanagement.model.entity.member.auditing;

/**
 * Modificación asociada a una solicitud, expresada sin valores personales.
 *
 * @param field campo afectado, por ejemplo {@code nif} o {@code iban}
 * @param description descripción segura para auditoría; nunca contiene el
 *                   valor anterior ni el propuesto
 */
public record DataRequestModification(
        String field,
        String description
) { }
