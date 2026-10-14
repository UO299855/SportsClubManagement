package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.FacilityGateway.FacilityDto;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.FacilityCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.FacilityService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FacilityServiceImpl implements FacilityService {
    @Override
    public Map<Team, List<Facility>> getFacilitiesByTeam() {
        try (Connection conn = new AppDatabase().getConnection()) {
            List<FacilityDto> facilityDtos = GatewayFactoryImpl
                    .getInstance()
                    .createFacilityGateway()
                    .findAll(conn);

            // Create an instance of a team for each Team present
            Map<Integer, Team> teamInstances = facilityDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .collect(Collectors.toMap(
                            FacilityDto::teamId,
                            dto -> new TeamBuilder()
                                    .withId(dto.teamId())
                                    .withName(dto.teamName())
                                    .build(),
                            (existing, replacement) -> existing //Avoids duplicates
                    ));

            // Turn DTOs into entities and group by team
            return facilityDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .map(dto -> FacilityCreator.createFacility(dto, teamInstances.get(dto.teamId())))
                    .collect(Collectors.groupingBy(Facility::getTeam));

        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new BusinessException(e);
        }
    }

    @Override
    public List<Facility> getAllFacilities() {
        try (Connection conn = new AppDatabase().getConnection()) {
            List<FacilityDto> facilityDtos = GatewayFactoryImpl
                    .getInstance()
                    .createFacilityGateway()
                    .findAll(conn);

            Map<Integer, Team> teamInstances = facilityDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .collect(Collectors.toMap(
                            FacilityDto::teamId,
                            dto -> new TeamBuilder()
                                    .withId(dto.teamId())
                                    .withName(dto.teamName())
                                    .build(),
                            (existing, replacement) -> existing
                    ));

            return facilityDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .map(dto -> FacilityCreator.createFacility(
                            dto,
                            teamInstances.get(dto.teamId())
                    ))
                    .toList();

        } catch (PersistenceException | SQLException e) {
            throw new BusinessException(e);
        }
    }
}
