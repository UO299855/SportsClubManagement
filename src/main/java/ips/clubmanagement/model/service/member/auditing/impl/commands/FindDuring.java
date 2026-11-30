package ips.clubmanagement.model.service.member.auditing.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;
import ips.clubmanagement.model.entity.member.auditing.DataRequestModification;
import ips.clubmanagement.model.entity.member.auditing.DataRequestStatus;
import ips.clubmanagement.model.entity.member.auditing.DataRequestType;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FindDuring implements Command<List<BaseDataRequest>> {
    private final LocalDate start;
    private final LocalDate end;

    public FindDuring(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<BaseDataRequest> execute(Connection conn) throws PersistenceException, BusinessException {
        if (start == null || end == null || end.isBefore(start)) {
            throw new BusinessException("El intervalo de auditoría no es válido.");
        }

        LocalDateTime from = start.atStartOfDay();
        LocalDateTime until = end.plusDays(1).atStartOfDay();
        Map<Integer, RequestData> requests = new LinkedHashMap<>();

        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT id, member_id, status, requested_at, reviewed_by_employee_id, "
                        + "reviewed_at FROM data_rectification_request "
                        + "WHERE requested_at >= ? AND requested_at < ?")) {
            statement.setObject(1, from);
            statement.setObject(2, until);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    int id = rows.getInt("id");
                    requests.put(id, new RequestData(
                            id,
                            rows.getInt("member_id"),
                            DataRequestType.RECTIFICATION,
                            DataRequestStatus.valueOf(rows.getString("status")),
                            toLocalDateTime(rows.getTimestamp("requested_at")),
                            toLocalDateTime(rows.getTimestamp("reviewed_at")),
                            (Integer) rows.getObject("reviewed_by_employee_id"),
                            new ArrayList<>()));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }

        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT request_id, field_name FROM data_rectification_change "
                        + "WHERE request_id IN (SELECT id FROM data_rectification_request "
                        + "WHERE requested_at >= ? AND requested_at < ?) ORDER BY request_id, field_name")) {
            statement.setObject(1, from);
            statement.setObject(2, until);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    RequestData request = requests.get(rows.getInt("request_id"));
                    if (request != null) {
                        request.modifications.add(new DataRequestModification(
                                rows.getString("field_name"),
                                rectificationDescription(request.status, rows.getString("field_name"))));
                    }
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }

        try (PreparedStatement statement = conn.prepareStatement(
                "SELECT id, member_id, requested_at, resolved_at, reviewed_by_employee_id "
                        + "FROM data_deletion_request WHERE requested_at >= ? AND requested_at < ?")) {
            statement.setObject(1, from);
            statement.setObject(2, until);
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    boolean resolved = rows.getTimestamp("resolved_at") != null;
                    DataRequestStatus status = resolved ? DataRequestStatus.ACCEPTED : DataRequestStatus.PENDING;
                    List<DataRequestModification> modifications = List.of(new DataRequestModification(
                            "personal_data", resolved
                                    ? "Se anonimizaron los datos personales"
                                    : "Se solicitó la anonimización de los datos personales"));
                    requests.put(-rows.getInt("id"), new RequestData(
                            rows.getInt("id"),
                            rows.getInt("member_id"),
                            DataRequestType.DELETION,
                            status,
                            toLocalDateTime(rows.getTimestamp("requested_at")),
                            toLocalDateTime(rows.getTimestamp("resolved_at")),
                            (Integer) rows.getObject("reviewed_by_employee_id"),
                            new ArrayList<>(modifications)));
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException(e);
        }

        return requests.values().stream()
                .map(RequestData::toRecord)
                .sorted(Comparator.comparing(BaseDataRequest::requestedAt)
                        .thenComparing(BaseDataRequest::requestId)
                        .reversed())
                .toList();
    }

    private String rectificationDescription(DataRequestStatus status, String field) {
        String label = switch (field) {
            case "name" -> "nombre";
            case "nif" -> "NIF";
            case "birth_date" -> "fecha de nacimiento";
            case "iban" -> "IBAN";
            case "large_family" -> "situación de familia numerosa";
            default -> "campo de datos personales";
        };
        return switch (status) {
            case ACCEPTED -> "Se actualizó el " + label;
            case REJECTED -> "Se rechazó la rectificación del " + label;
            case PENDING -> "Se solicitó la rectificación del " + label;
        };
    }

    private LocalDateTime toLocalDateTime(java.sql.Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private static final class RequestData {
        private final int requestId;
        private final int memberId;
        private final DataRequestType type;
        private final DataRequestStatus status;
        private final LocalDateTime requestedAt;
        private final LocalDateTime reviewedAt;
        private final Integer reviewedByEmployeeId;
        private final List<DataRequestModification> modifications;

        private RequestData(int requestId, int memberId, DataRequestType type, DataRequestStatus status,
                            LocalDateTime requestedAt, LocalDateTime reviewedAt, Integer reviewedByEmployeeId,
                            List<DataRequestModification> modifications) {
            this.requestId = requestId;
            this.memberId = memberId;
            this.type = type;
            this.status = status;
            this.requestedAt = requestedAt;
            this.reviewedAt = reviewedAt;
            this.reviewedByEmployeeId = reviewedByEmployeeId;
            this.modifications = modifications;
        }

        private BaseDataRequest toRecord() {
            return new BaseDataRequest(requestId, memberId, type, status, requestedAt, reviewedAt,
                    reviewedByEmployeeId, modifications);
        }
    }
}
