package ips.clubmanagement.db.tdg.inscription.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

public class InscriptionGatewayImpl implements InscriptionGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/inscription.properties");

    @Override
    public List<InscriptionDto> findByCourseAndMonth(int courseId, LocalDate month, Connection conn) {
        return AppDatabase.executeQueryPojo(InscriptionDto.class,
                QUERIES.getProperty("inscription.findByCourseAndMonth"), conn, courseId, month);
    }

    @Override
    public List<WaitingMemberDto> findWaitingList(int courseId, LocalDate month, Connection conn) {
        return AppDatabase.executeQueryPojo(WaitingMemberDto.class,
                QUERIES.getProperty("inscription.findWaitingList"), conn, courseId, month);
    }

    @Override
    public int insertWaitingMember(int courseId, int memberId, LocalDate month, Connection conn) {
        return AppDatabase.executeInsert(QUERIES.getProperty("inscription.insertWaitingMember"),
                conn, courseId, memberId, month);
    }

    @Override
    public boolean deleteWaitingMember(int id, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("inscription.deleteWaitingMember"), conn, id) > 0;
    }

    @Override
    public Optional<InscriptionDto> findById(int id, Connection conn) {
        String query = QUERIES.getProperty("inscription.findById");
        List<InscriptionDto> dtos = AppDatabase.executeQueryPojo(
                InscriptionDto.class, query, conn, id);
        if (dtos.isEmpty()) return Optional.empty();
        return Optional.of(dtos.get(0));
    }

    @Override
    public List<InscriptionDto> findAll(Connection conn) {
        String query = QUERIES.getProperty("inscription.findAll");
        return AppDatabase.executeQueryPojo(InscriptionDto.class, query, conn);
    }

    @Override
    public int insert(InscriptionDto inscription, Connection conn) {
        String query = QUERIES.getProperty("inscription.insert");
        return AppDatabase.executeInsert(query, conn,
                inscription.memberId(),
                inscription.courseId(),
                inscription.inscriptionDate(),
                inscription.inscriptionMonth()
        );
    }

    @Override
    public boolean update(InscriptionDto inscription, Connection conn) {
        String query = QUERIES.getProperty("inscription.update");
        int rowsAffected = AppDatabase.executeUpdate(query, conn,
                inscription.memberId(),
                inscription.courseId(),
                inscription.inscriptionDate(),
                inscription.inscriptionMonth(),
                inscription.id()
        );
        return rowsAffected > 0;
    }

    @Override
    public boolean delete(int id, Connection conn) {
        String query = QUERIES.getProperty("inscription.delete");
        int rowsAffected = AppDatabase.executeUpdate(query, conn, id);
        return rowsAffected > 0;
    }
}
