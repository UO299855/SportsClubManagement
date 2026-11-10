package ips.clubmanagement.db.tdg.member.impl;

import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

public class MemberGatewayImpl implements MemberGateway {

    private static final Properties QUERIES =
            PropertiesUtil.loadFromFile(
                    "src/main/resources/queries/member.properties"
            );

    @Override
    public int insert(MemberDto member, Connection conn) throws PersistenceException {
        return AppDatabase.executeInsert(QUERIES.getProperty("member.insert"), conn,
                member.name(), member.birthDate(), member.largeFamily(), member.iban(), member.nif());
    }

    @Override
    public Optional<MemberDto> findById(
            int memberId,
            Connection conn) throws PersistenceException {

        return this.findByIds(
                List.of(memberId),
                conn
        ).stream().findFirst();
    }

    @Override
    public List<MemberDto> findByIds(Collection<Integer> memberIds, Connection conn) throws PersistenceException {
        if (memberIds.isEmpty()) return List.of();
        String query = PropertiesUtil.fillPlaceholders(QUERIES, "member.findByIds", memberIds);
        return AppDatabase.executeQueryPojo(
                MemberDto.class,
                query,
                conn,
                memberIds.toArray()
        );
    }

    @Override
    public List<MemberDto> findAll(
            Connection conn) throws PersistenceException {

        return AppDatabase.executeQueryPojo(
                MemberDto.class,
                QUERIES.getProperty("member.findAll"),
                conn
        );
    }
}
