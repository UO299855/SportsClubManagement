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
            Boolean largeFamily
    ) {}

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
