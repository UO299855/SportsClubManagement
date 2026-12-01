package ips.clubmanagement.model.service.member;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.CommandExecutor;

public class RectificationService {
    public static final Map<String, String> FIELDS = Map.of(
            "name", "Nombre", "nif", "NIF", "birth_date", "Fecha de nacimiento",
            "iban", "IBAN", "large_family", "Familia numerosa");

    public record Change(String field, String original, String proposed) { }
    public record Request(int id, int memberId, String memberName, String nif, String status,
                          String requestedAt, String reason, List<Change> changes) { }
    public record Resolution(int id, String status, String requestedAt, String reviewedAt,
                             String reason, boolean read, List<Change> changes) { }

    public void rejectExpiredRequests() {
        CommandExecutor.execute(conn -> {
            try (PreparedStatement statement = conn.prepareStatement(
                    "UPDATE data_rectification_request SET status = 'REJECTED', reviewed_at = CURRENT_TIMESTAMP, "
                    + "review_reason = 'Plazo de siete días agotado' WHERE status = 'PENDING' "
                    + "AND requested_at <= DATEADD('DAY', -7, CURRENT_TIMESTAMP)")) {
                statement.executeUpdate();
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public List<Resolution> findResolutions(int memberId) {
        return CommandExecutor.execute(conn -> {
            try {
                List<Resolution> result = new ArrayList<>();
                try (PreparedStatement statement = conn.prepareStatement(
                        "SELECT id, status, requested_at, reviewed_at, review_reason, notification_read_at "
                        + "FROM data_rectification_request WHERE member_id = ? AND status IN ('ACCEPTED', 'REJECTED') "
                        + "ORDER BY reviewed_at DESC, id DESC")) {
                    statement.setInt(1, memberId);
                    try (ResultSet rows = statement.executeQuery()) {
                        while (rows.next()) result.add(new Resolution(rows.getInt(1), rows.getString(2),
                                rows.getString(3), rows.getString(4), rows.getString(5),
                                rows.getTimestamp(6) != null, readChanges(conn, rows.getInt(1))));
                    }
                }
                return result;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public void markResolutionRead(int memberId, int requestId) {
        CommandExecutor.execute(conn -> {
            try (PreparedStatement statement = conn.prepareStatement(
                    "UPDATE data_rectification_request SET notification_read_at = CURRENT_TIMESTAMP "
                    + "WHERE id = ? AND member_id = ? AND status IN ('ACCEPTED', 'REJECTED') "
                    + "AND notification_read_at IS NULL")) {
                statement.setInt(1, requestId);
                statement.setInt(2, memberId);
                statement.executeUpdate();
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public void create(int memberId, Map<String, String> proposed) {
        CommandExecutor.execute(conn -> {
            try {
                Map<String, String> current = readMember(conn, memberId);
                try (PreparedStatement anonymized = conn.prepareStatement(
                        "SELECT id FROM data_deletion_request WHERE member_id = ? AND resolved_at IS NOT NULL")) {
                    anonymized.setInt(1, memberId);
                    try (ResultSet rows = anonymized.executeQuery()) {
                        if (rows.next()) throw new BusinessException("La cuenta ha sido anonimizada.");
                    }
                }
                Map<String, String> changes = new LinkedHashMap<>();
                for (var entry : proposed.entrySet()) {
                    if (!FIELDS.containsKey(entry.getKey())) throw new BusinessException("Campo no modificable.");
                    String value = normalize(entry.getKey(), entry.getValue());
                    if (!Objects.equals(value, current.get(entry.getKey()))) changes.put(entry.getKey(), value);
                }
                if (changes.isEmpty()) throw new BusinessException("Debes modificar al menos un campo.");
                int id;
                try (PreparedStatement statement = conn.prepareStatement(
                        "INSERT INTO data_rectification_request (member_id) VALUES (?)", Statement.RETURN_GENERATED_KEYS)) {
                    statement.setInt(1, memberId);
                    statement.executeUpdate();
                    try (ResultSet keys = statement.getGeneratedKeys()) { keys.next(); id = keys.getInt(1); }
                }
                try (PreparedStatement statement = conn.prepareStatement("INSERT INTO data_rectification_change "
                        + "(request_id, field_name, original_value, proposed_value) VALUES (?, ?, ?, ?)")) {
                    for (var change : changes.entrySet()) {
                        statement.setInt(1, id);
                        statement.setString(2, change.getKey());
                        statement.setString(3, current.get(change.getKey()));
                        statement.setString(4, change.getValue());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public List<Request> findAll(Integer memberId) {
        return CommandExecutor.execute(conn -> {
            try {
                List<Request> result = new ArrayList<>();
                String sql = "SELECT r.id, r.member_id, m.name, m.nif, r.status, r.requested_at, r.review_reason "
                        + "FROM data_rectification_request r JOIN club_member m ON m.id = r.member_id "
                        + "WHERE m.is_active = TRUE "
                        + (memberId == null ? "" : "AND r.member_id = ? ") + "ORDER BY r.id DESC";
                try (PreparedStatement statement = conn.prepareStatement(sql)) {
                    if (memberId != null) statement.setInt(1, memberId);
                    try (ResultSet rows = statement.executeQuery()) {
                        while (rows.next()) result.add(new Request(rows.getInt(1), rows.getInt(2), rows.getString(3),
                                rows.getString(4), rows.getString(5), rows.getString(6), rows.getString(7),
                                readChanges(conn, rows.getInt(1))));
                    }
                }
                return result;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public void resolve(int requestId, int employeeId, boolean accept, String reason) {
        if (!accept && (reason == null || reason.isBlank())) throw new BusinessException("Debes indicar el motivo del rechazo.");
        if (reason != null && reason.length() > 300) throw new BusinessException("El motivo no puede superar 300 caracteres.");
        CommandExecutor.execute(conn -> {
            try {
                try (PreparedStatement role = conn.prepareStatement("SELECT role, is_active FROM employee WHERE id = ?")) {
                    role.setInt(1, employeeId);
                    try (ResultSet row = role.executeQuery()) {
                        if (!row.next() || !"DATA_MANAGER".equals(row.getString(1)) || !row.getBoolean(2))
                            throw new BusinessException("Solo el responsable de datos activo puede resolver solicitudes.");
                    }
                }
                int memberId;
                try (PreparedStatement request = conn.prepareStatement("SELECT member_id, status, requested_at <= DATEADD('DAY', -7, CURRENT_TIMESTAMP) FROM data_rectification_request WHERE id = ? FOR UPDATE")) {
                    request.setInt(1, requestId);
                    try (ResultSet row = request.executeQuery()) {
                        if (!row.next() || !"PENDING".equals(row.getString(2))) throw new BusinessException("La solicitud ya no está pendiente.");
                        if (row.getBoolean(3)) throw new BusinessException("El plazo ha vencido; la solicitud se rechazará automáticamente.");
                        memberId = row.getInt(1);
                    }
                }
                if (accept) {
                    Map<String, String> current = readMember(conn, memberId);
                    for (Change change : readChanges(conn, requestId)) {
                        if (!FIELDS.containsKey(change.field())) throw new BusinessException("Campo no modificable.");
                        if (!Objects.equals(current.get(change.field()), change.original()))
                            throw new BusinessException("Los datos han cambiado desde la solicitud. Revísala antes de resolverla.");
                        String value = normalize(change.field(), change.proposed());
                        try (PreparedStatement update = conn.prepareStatement("UPDATE club_member SET " + change.field() + " = ? WHERE id = ?")) {
                            if ("birth_date".equals(change.field()) && value != null) update.setDate(1, java.sql.Date.valueOf(value));
                            else if ("large_family".equals(change.field())) update.setBoolean(1, Boolean.parseBoolean(value));
                            else update.setString(1, value);
                            update.setInt(2, memberId);
                            update.executeUpdate();
                        }
                    }
                }
                try (PreparedStatement update = conn.prepareStatement("UPDATE data_rectification_request SET status = ?, reviewed_by_employee_id = ?, reviewed_at = CURRENT_TIMESTAMP, review_reason = ? WHERE id = ?")) {
                    update.setString(1, accept ? "ACCEPTED" : "REJECTED");
                    update.setInt(2, employeeId);
                    update.setString(3, accept ? null : reason.trim());
                    update.setInt(4, requestId);
                    update.executeUpdate();
                }
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    private Map<String, String> readMember(Connection conn, int id) throws SQLException {
        try (PreparedStatement statement = conn.prepareStatement("SELECT name, nif, birth_date, iban, large_family FROM club_member WHERE id = ? FOR UPDATE")) {
            statement.setInt(1, id);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) throw new BusinessException("No existe el socio.");
                Map<String, String> values = new LinkedHashMap<>();
                values.put("name", row.getString(1)); values.put("nif", row.getString(2));
                values.put("birth_date", row.getString(3)); values.put("iban", row.getString(4));
                values.put("large_family", Boolean.toString(row.getBoolean(5)));
                return values;
            }
        }
    }

    private List<Change> readChanges(Connection conn, int id) throws SQLException {
        List<Change> changes = new ArrayList<>();
        try (PreparedStatement statement = conn.prepareStatement("SELECT field_name, original_value, proposed_value FROM data_rectification_change WHERE request_id = ? ORDER BY field_name")) {
            statement.setInt(1, id);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) changes.add(new Change(rows.getString(1), rows.getString(2), rows.getString(3)));
            }
        }
        return changes;
    }

    private String normalize(String field, String input) {
        String value = input == null ? "" : input.trim();
        if ((field.equals("name") || field.equals("nif")) && value.isEmpty()) throw new BusinessException(FIELDS.get(field) + " es obligatorio.");
        if ((field.equals("name") && value.length() > 100) || (field.equals("nif") && value.length() > 20)
                || (field.equals("iban") && value.length() > 34)) throw new BusinessException(FIELDS.get(field) + " es demasiado largo.");
        if (field.equals("birth_date") && !value.isEmpty()) {
            try { if (LocalDate.parse(value).isAfter(LocalDate.now())) throw new BusinessException("La fecha de nacimiento no puede ser futura."); }
            catch (java.time.format.DateTimeParseException e) { throw new BusinessException("La fecha debe tener formato AAAA-MM-DD."); }
        }
        if (field.equals("large_family") && !value.equals("true") && !value.equals("false")) throw new BusinessException("Valor de familia numerosa no válido.");
        return value.isEmpty() ? null : value;
    }
}
