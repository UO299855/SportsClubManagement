package ips.clubmanagement.db.tdg.member;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import ips.clubmanagement.db.exception.PersistenceException;

public interface MemberGateway {

    record MemberDto(
            Integer id,
            String name,
            LocalDate birthDate,
            Boolean largeFamily,
            String iban,
            String nif,
            Boolean isActive
    ) {
        public MemberDto(Integer id, String name, LocalDate birthDate, Boolean largeFamily, String iban, String nif) {
            this(id, name, birthDate, largeFamily, iban, nif, true);
        }

        public MemberDto(Integer id, String name, LocalDate birthDate, Boolean largeFamily) {
            this(id, name, birthDate, largeFamily, null, null);
        }
    }

    int insert(MemberDto member, Connection conn) throws PersistenceException;

    Optional<MemberDto> findById(
            int memberId,
            Connection conn
    ) throws PersistenceException;

    List<MemberDto> findByIds(
            Collection<Integer> memberIds,
            Connection conn
    ) throws PersistenceException;

    List<MemberDto> findAll(
            Connection conn
    ) throws PersistenceException;
}
