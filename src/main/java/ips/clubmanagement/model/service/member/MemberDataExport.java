package ips.clubmanagement.model.service.member;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.CommandExecutor;

public class MemberDataExport {
    public void export(int memberId, Path destination) {
        Map<String, Object> data = CommandExecutor.execute(conn -> {
            try {
                Map<String, Object> result = new LinkedHashMap<>();
                List<Map<String, Object>> member = query(conn, "SELECT * FROM club_member WHERE id = ?", memberId);
                if (member.isEmpty()) throw new BusinessException("No existe el socio.");
                result.put("socio", member.get(0));
                result.put("inscripciones", query(conn, "SELECT * FROM inscriptions WHERE member_id = ?", memberId));
                result.put("lista_espera", query(conn, "SELECT * FROM course_waiting_list WHERE member_id = ?", memberId));
                result.put("recibos", query(conn, "SELECT * FROM receipt WHERE member_id = ?", memberId));
                result.put("cursillos_recibo", query(conn, "SELECT rc.* FROM receipt_course rc JOIN receipt r ON r.id = rc.receipt_id WHERE r.member_id = ?", memberId));
                result.put("cuotas_retroactivas", query(conn, "SELECT * FROM retroactive_fee WHERE member_id = ?", memberId));
                result.put("compras_bonos", query(conn, "SELECT * FROM voucher_purchase WHERE member_id = ?", memberId));
                result.put("bonos", query(conn, "SELECT v.* FROM voucher v JOIN voucher_purchase p ON p.id = v.purchase_id WHERE p.member_id = ?", memberId));
                result.put("usos_bonos", query(conn, "SELECT u.* FROM voucher_use u JOIN voucher v ON v.id = u.voucher_id JOIN voucher_purchase p ON p.id = v.purchase_id WHERE p.member_id = ?", memberId));
                result.put("reservas", query(conn, "SELECT DISTINCT r.* FROM reservation r LEFT JOIN reservation_member rm ON rm.reservation_id = r.id WHERE r.organizer_member_id = ? OR rm.member_id = ?", memberId, memberId));
                result.put("participaciones_reserva", query(conn, "SELECT * FROM reservation_member WHERE member_id = ?", memberId));
                result.put("solicitudes_rectificacion", query(conn, "SELECT * FROM data_rectification_request WHERE member_id = ?", memberId));
                result.put("cambios_solicitados", query(conn, "SELECT c.* FROM data_rectification_change c JOIN data_rectification_request r ON r.id = c.request_id WHERE r.member_id = ?", memberId));
                result.put("ficheros_bancarios", query(conn, "SELECT b.* FROM bank_files b JOIN receipt r ON r.id = b.receipt_id WHERE r.member_id = ?", memberId));
                result.put("lotes_recibo", query(conn, "SELECT i.* FROM receipt_batch_item i JOIN receipt r ON r.id = i.receipt_id WHERE r.member_id = ?", memberId));
                return result;
            } catch (SQLException e) { throw new PersistenceException(e); }
        });
        try {
            new ObjectMapper().writerWithDefaultPrettyPrinter().writeValue(destination.toFile(), data);
        } catch (IOException e) {
            throw new BusinessException("No se ha podido guardar el archivo: " + e.getMessage());
        }
    }

    private List<Map<String, Object>> query(Connection conn, String sql, int... ids) throws SQLException {
        List<Map<String, Object>> result = new ArrayList<>();
        try (PreparedStatement statement = conn.prepareStatement(sql)) {
            for (int i = 0; i < ids.length; i++) statement.setInt(i + 1, ids[i]);
            try (ResultSet rows = statement.executeQuery()) {
                ResultSetMetaData metadata = rows.getMetaData();
                while (rows.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= metadata.getColumnCount(); i++) {
                        Object value = rows.getObject(i);
                        if (value instanceof java.util.Date || value instanceof java.time.temporal.TemporalAccessor) value = value.toString();
                        row.put(metadata.getColumnLabel(i).toLowerCase(java.util.Locale.ROOT), value);
                    }
                    result.add(row);
                }
            }
        }
        return result;
    }
}
