package ips.clubmanagement.db.tdg.facility;

import ips.clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface FacilityGateway {

    record FacilityDto(
            Integer id,
            String name,
            String type,
            Integer teamId,
            String teamName,
            Integer capacity,
            String alias
    ) {}

    Optional<FacilityDto> findById(int id, Connection conn)throws PersistenceException;
    List<FacilityDto> findByIds(Collection<Integer> ids, Connection conn)throws PersistenceException;

    boolean exists(int facilityId, Connection conn) throws PersistenceException;
    List<FacilityDto> findAll(Connection conn)throws PersistenceException;
    List<FacilityDto> findByTeamId(int teamId, Connection conn)throws PersistenceException;
    int insert(FacilityDto facility, Connection conn) throws PersistenceException;
    boolean update(FacilityDto facility, Connection conn) throws PersistenceException;
    boolean delete(int id, Connection conn) throws PersistenceException;
    List<FacilityDto> findWithoutTeam(Connection conn) throws PersistenceException;
    Map<Integer, List<FacilityDto>> facilitiesByTeam(Connection conn) throws PersistenceException;
}
