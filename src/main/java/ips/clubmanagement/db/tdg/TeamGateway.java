package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.PersistenceException;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface TeamGateway {

    record TeamDto(
            Integer id,
            String name
    ) {}

    Optional<TeamDto> findById(int id, Connection conn) throws PersistenceException;
    List<TeamDto> findAll(Connection conn) throws PersistenceException;
    int insert(TeamDto team, Connection conn) throws PersistenceException;
    boolean update(TeamDto team, Connection conn) throws PersistenceException;
    boolean delete(int id,Connection conn) throws PersistenceException;
}