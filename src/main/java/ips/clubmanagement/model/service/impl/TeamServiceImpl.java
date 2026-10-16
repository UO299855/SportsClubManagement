package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.AppDbSetupException;
import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.TeamGateway;
import ips.clubmanagement.db.tdg.builder.TeamDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Employee;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.ScheduleService;
import ips.clubmanagement.model.service.TeamService;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class TeamServiceImpl implements TeamService {

    private final ScheduleGateway schGtw = Factories.persistence.createScheduleGateway();
    private final TeamGateway teamGtw = Factories.persistence.createTeamGateway();
    private ScheduleService schSrv;


    @Override
    public List<Employee> getAllEmployeesForThisTeam(Team team) {
        return List.of();
    }

    @Override
    public List<Team> getAllTeams() {
        return List.of();
    }

    private ScheduleService getScheduleService() {
        if(this.schSrv == null) this.schSrv = Factories.service.createScheduleService();
        return this.schSrv;
    }

    @Override
    public Team createTeam(String teamName, List<Integer> employeeIds, List<Integer> facilityIds) {
        if(teamName.isBlank()) throw new BusinessException("El nombre de equipo no puede estar en blanco");
        if(employeeIds.size() < 2) throw new BusinessException("Un equipo debe contener al menos 2 empleados");
        if(facilityIds.isEmpty()) throw new BusinessException("Un equipo debe gestionar al menos una instalación");

        try(Connection conn = new AppDatabase().getConnection()) {
            try {
                List<Schedule> teamSchedule = schGtw
                        .findByIds(employeeIds, conn)
                        .stream().map(
                                dto -> ScheduleCreator.createSchedule(dto, null)
                        ).toList();
                // Throws exception if not suitable
                getScheduleService().checkWorkCoverage(teamSchedule);

                int teamId = teamGtw.insert(new TeamDtoBuilder().withName(teamName).build(), conn);
                if(!teamGtw.updateEmployees(teamId, employeeIds, conn))
                    throw new BusinessException("No se pudieron actualizar los empleados del equipo");
                if(!teamGtw.updateFacilities(teamId, facilityIds, conn))
                    throw new BusinessException("No se pudieron actualizar las instalaciones del equipo");
                return new TeamBuilder().withName(teamName).withId(teamId).build();
            } catch(PersistenceException e) {
                conn.rollback();
                throw new BusinessException(e);
            }
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
    
}
