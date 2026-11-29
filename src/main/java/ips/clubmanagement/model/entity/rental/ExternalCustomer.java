package ips.clubmanagement.model.entity.rental;

/**
 * Tercero (empresa o entidad) que alquila una instalación del club.
 */
public record ExternalCustomer(
        Integer id,
        String legalName,
        String taxId,
        String contactEmail,
        String contactPhone
) {
    @Override
    public String toString() {
        return legalName + " (" + taxId + ")";
    }
}
