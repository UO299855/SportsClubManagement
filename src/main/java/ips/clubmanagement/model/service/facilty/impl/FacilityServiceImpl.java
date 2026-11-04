package ips.clubmanagement.model.service.facilty.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.facility.FacilityGateway.FacilityDto;
import ips.clubmanagement.db.tdg.impl.GatewayFactoryImpl;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.FacilityCreator;
import ips.clubmanagement.model.entity.creation.TeamCreator;
import ips.clubmanagement.model.service.facilty.FacilityService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class FacilityServiceImpl implements FacilityService {
    @Override
    public Map<Team, List<Facility>> getFacilitiesByTeam() {
        return getFacilitiesByTeam(false);
    }

    @Override
    public Map<Team, List<Facility>> getFacilitiesByTeam(boolean keepNulls) {
        try (Connection conn = new AppDatabase().getConnection()) {
            List<FacilityDto> facilityDtos = Factories.persistence.createFacilityGateway().findAll(conn);

            // Create an instance of a team for each Team present
            Map<Integer, Team> teamInstances = facilityDtos.stream()
                    .filter(dto -> dto.teamId() != null)
                    .collect(Collectors.toMap(
                            FacilityDto::teamId,
                            dto -> new TeamCreator()
                                    .withId(dto.teamId())
                                    .withName(dto.teamName())
                                    .build(),
                            (existing, replacement) -> existing //Avoids duplicates
                    ));

            // Turn DTOs into entities and group by team
            return facilityDtos.stream()
                    .filter(dto -> keepNulls || dto.teamId() != null)
                    .map(dto -> {
                        if(dto.teamId() == null) return FacilityCreator.createFacility(dto, null);
                        return FacilityCreator.createFacility(dto, teamInstances.get(dto.teamId()));
                    }).collect(Collectors.groupingBy(Facility::getTeam));

        } catch (PersistenceException e) {
            throw new BusinessException(e);
        } catch (SQLException e) {
            throw new BusinessException(e);
        }
    }

    @Override
    public List<Facility> facilitesWithoutTeam() {
        try (Connection conn = new AppDatabase().getConnection()) {
            return Factories.persistence.createFacilityGateway()
                    .findWithoutTeam(conn)
                    .stream()
                    .map(FacilityCreator::createFacility)
                    .toList();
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
                            dto -> new TeamCreator()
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
