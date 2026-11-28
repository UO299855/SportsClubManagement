package ips.clubmanagement.model.service.member;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.CommandExecutor;

public class DataDeletionService {
    public record Request(int id, String memberName, String nif, String requestedAt, boolean resolved) { }

    public void create(int memberId) {
        CommandExecutor.execute(conn -> {
            try (PreparedStatement member = conn.prepareStatement(
                    "SELECT id FROM club_member WHERE id = ? FOR UPDATE")) {
                member.setInt(1, memberId);
                try (ResultSet rows = member.executeQuery()) {
                    if (!rows.next()) throw new BusinessException("El socio no existe.");
                }
                try (PreparedStatement existing = conn.prepareStatement(
                        "SELECT id FROM data_deletion_request WHERE member_id = ?")) {
                    existing.setInt(1, memberId);
                    try (ResultSet rows = existing.executeQuery()) {
                        if (rows.next()) throw new BusinessException("Ya tienes una solicitud de eliminación pendiente.");
                    }
                }
                try (PreparedStatement insert = conn.prepareStatement(
                        "INSERT INTO data_deletion_request (member_id) VALUES (?)")) {
                    insert.setInt(1, memberId);
                    insert.executeUpdate();
                }
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public List<Request> findAll() {
        return CommandExecutor.execute(conn -> {
            try (PreparedStatement statement = conn.prepareStatement(
                    "SELECT r.id, m.name, m.nif, r.requested_at, r.resolved_at FROM data_deletion_request r "
                    + "JOIN club_member m ON m.id = r.member_id WHERE m.is_active = TRUE ORDER BY r.requested_at, r.id");
                 ResultSet rows = statement.executeQuery()) {
                List<Request> requests = new ArrayList<>();
                while (rows.next()) requests.add(new Request(rows.getInt(1), rows.getString(2), rows.getString(3),
                        rows.getString(4), rows.getTimestamp(5) != null));
                return requests;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public List<Integer> findAnonymizedMemberIds() {
        return CommandExecutor.execute(conn -> {
            try (PreparedStatement statement = conn.prepareStatement(
                    "SELECT id FROM club_member WHERE is_active = FALSE");
                 ResultSet rows = statement.executeQuery()) {
                List<Integer> ids = new ArrayList<>();
                while (rows.next()) ids.add(rows.getInt(1));
                return ids;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    public void accept(int requestId, int employeeId) {
        accept(requestId, employeeId, false);
    }

    public void acceptExpiredRequests() {
        List<Integer> expired = CommandExecutor.execute(conn -> {
            try (PreparedStatement statement = conn.prepareStatement(
                    "SELECT id FROM data_deletion_request WHERE resolved_at IS NULL "
                    + "AND requested_at <= DATEADD('DAY', -7, CURRENT_TIMESTAMP)");
                 ResultSet rows = statement.executeQuery()) {
                List<Integer> ids = new ArrayList<>();
                while (rows.next()) ids.add(rows.getInt(1));
                return ids;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
        for (int id : expired) accept(id, null, true);
    }

    private void accept(int requestId, Integer employeeId, boolean automatic) {
        CommandExecutor.execute(conn -> {
            try {
                if (!automatic) try (PreparedStatement role = conn.prepareStatement("SELECT role, is_active FROM employee WHERE id = ?")) {
                    role.setInt(1, employeeId);
                    try (ResultSet row = role.executeQuery()) {
                        if (!row.next() || !"DATA_MANAGER".equals(row.getString(1)) || !row.getBoolean(2))
                            throw new BusinessException("Solo el responsable de datos activo puede tramitar solicitudes.");
                    }
                }
                int memberId;
                try (PreparedStatement request = conn.prepareStatement(
                        "SELECT member_id, resolved_at, requested_at <= DATEADD('DAY', -7, CURRENT_TIMESTAMP) "
                        + "FROM data_deletion_request WHERE id = ? FOR UPDATE")) {
                    request.setInt(1, requestId);
                    try (ResultSet row = request.executeQuery()) {
                        if (!row.next() || row.getTimestamp(2) != null) {
                            if (automatic) return null;
                            throw new BusinessException("La solicitud ya no está pendiente.");
                        }
                        if (automatic && !row.getBoolean(3)) return null;
                        if (!automatic && row.getBoolean(3))
                            throw new BusinessException("El plazo ha vencido; la solicitud se aceptará automáticamente.");
                        memberId = row.getInt(1);
                    }
                }
                String name;
                String nif;
                String iban;
                java.sql.Date birthDate;
                try (PreparedStatement member = conn.prepareStatement(
                        "SELECT name, nif, iban, birth_date FROM club_member WHERE id = ? FOR UPDATE")) {
                    member.setInt(1, memberId);
                    try (ResultSet row = member.executeQuery()) {
                        if (!row.next()) throw new BusinessException("El socio no existe.");
                        name = row.getString(1);
                        nif = row.getString(2);
                        iban = row.getString(3);
                        birthDate = row.getDate(4);
                    }
                }
                try (PreparedStatement member = conn.prepareStatement(
                        "UPDATE club_member SET name = ?, nif = ?, birth_date = ?, iban = ?, "
                        + "large_family = FALSE, data_terms_accepted = FALSE, is_active = FALSE WHERE id = ?")) {
                    member.setString(1, maskValue(name));
                    member.setString(2, maskValue(nif));
                    member.setDate(3, birthDate == null ? null
                            : java.sql.Date.valueOf(birthDate.toLocalDate().withDayOfYear(1)));
                    member.setString(4, maskValue(iban));
                    member.setInt(5, memberId);
                    member.executeUpdate();
                }
                try (PreparedStatement changes = conn.prepareStatement(
                        "UPDATE data_rectification_change SET original_value = NULL, proposed_value = NULL "
                        + "WHERE request_id IN (SELECT id FROM data_rectification_request WHERE member_id = ?)")) {
                    changes.setInt(1, memberId);
                    changes.executeUpdate();
                }
                try (PreparedStatement requests = conn.prepareStatement(
                        "UPDATE data_rectification_request SET review_reason = CASE WHEN status = 'PENDING' "
                        + "THEN 'Cuenta anonimizada' WHEN status = 'REJECTED' THEN '-' ELSE NULL END, "
                        + "reviewed_at = CASE WHEN status = 'PENDING' THEN CURRENT_TIMESTAMP ELSE reviewed_at END, "
                        + "status = CASE WHEN status = 'PENDING' THEN 'REJECTED' ELSE status END WHERE member_id = ?")) {
                    requests.setInt(1, memberId);
                    requests.executeUpdate();
                }
                try (PreparedStatement update = conn.prepareStatement(
                        "UPDATE data_deletion_request SET resolved_at = CURRENT_TIMESTAMP, reviewed_by_employee_id = ? WHERE id = ?")) {
                    if (employeeId == null) update.setNull(1, java.sql.Types.INTEGER);
                    else update.setInt(1, employeeId);
                    update.setInt(2, requestId);
                    update.executeUpdate();
                }
                return null;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
    }

    private String maskValue(String value) {
        if (value == null) return null;
        StringBuilder masked = new StringBuilder();
        int position = 0;
        for (int offset = 0; offset < value.length();) {
            int character = value.codePointAt(offset);
            if (position % 3 == 0) masked.appendCodePoint(character);
            else masked.append('-');
            offset += Character.charCount(character);
            position++;
        }
        return masked.toString();
    }
}
