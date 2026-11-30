package ips.clubmanagement.model.entity.member.auditing;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Representación común y anonimizada de una solicitud de datos personales.
 *
 * No incluye nombre, NIF, IBAN ni valores antiguos o nuevos. El identificador
 * del socio y el del empleado son únicamente referencias técnicas para
 * relacionar el evento con el resto del sistema.
 *
 * @param requestId identificador de la solicitud
 * @param memberId identificador técnico del socio
 * @param type rectificación o eliminación
 * @param status estado actual de la solicitud
 * @param requestedAt momento en que se creó la solicitud
 * @param reviewedAt momento en que fue resuelta, o {@code null} si sigue pendiente
 * @param reviewedByEmployeeId identificador técnico del responsable que la resolvió
 *                            o {@code null} si sigue pendiente
 * @param reviewReason motivo de la resolución, si existe
 * @param modifications campos afectados, descritos sin exponer sus valores
 */
public record BaseDataRequest(
        int requestId,
        int memberId,
        DataRequestType type,
        DataRequestStatus status,
        LocalDateTime requestedAt,
        LocalDateTime reviewedAt,
        Integer reviewedByEmployeeId,
        String reviewReason,
        List<DataRequestModification> modifications
) {
    public BaseDataRequest {
        modifications = modifications == null ? List.of() : List.copyOf(modifications);
    }
}
