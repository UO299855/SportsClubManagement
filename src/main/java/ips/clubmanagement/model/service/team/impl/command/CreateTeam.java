package ips.clubmanagement.model.service.team.impl.command;

import ips.clubmanagement.db.PersistenceException;
import ips.clubmanagement.db.tdg.ScheduleGateway;
import ips.clubmanagement.db.tdg.TeamGateway;
import ips.clubmanagement.db.tdg.builder.TeamDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.ScheduleService;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class CreateTeam implements Command<Team> {

    private final ScheduleGateway schGtw = Factories.persistence.createScheduleGateway();
    private final TeamGateway teamGtw = Factories.persistence.createTeamGateway();
    private final ScheduleService scheduleService = Factories.service.createScheduleService();


    private final String teamName;
    private final List<Integer> employeeIds;
    private final List<Integer> facilityIds;

    public CreateTeam(String teamName, List<Integer> employeeIds, List<Integer> facilityIds) {
        if(teamName.isBlank()) throw new BusinessException("El nombre de equipo no puede estar en blanco");
        if(employeeIds.size() < 2) throw new BusinessException("Un equipo debe contener al menos 2 empleados");
        if(facilityIds.isEmpty()) throw new BusinessException("Un equipo debe gestionar al menos una instalación");

        this.teamName = teamName;
        this.employeeIds = employeeIds;
        this.facilityIds = facilityIds;
    }

    @Override
    public Team execute(Connection conn) throws PersistenceException {
        List<Schedule> teamSchedule = schGtw
                .findByEmployeeIds(employeeIds, conn)
                .stream().map(
                        dto -> ScheduleCreator.createSchedule(dto, null)
                ).toList();
        // Throws exception if not suitable
        scheduleService.checkWorkCoverage(teamSchedule);

        // TODO mirar si los empleados y las instalaciones están sin equipo

        int teamId = teamGtw.insert(new TeamDtoBuilder().withName(teamName).build(), conn);
        if(!teamGtw.updateEmployees(teamId, employeeIds, conn))
            throw new BusinessException("No se pudieron actualizar los empleados del equipo");
        if(!teamGtw.updateFacilities(teamId, facilityIds, conn))
            throw new BusinessException("No se pudieron actualizar las instalaciones del equipo");
        return new TeamBuilder().withName(teamName).withId(teamId).build();
    }
}
