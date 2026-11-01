package ips.clubmanagement.model.service.team.impl.command;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.team.TeamGateway;
import ips.clubmanagement.db.tdg.team.TeamDtoBuilder;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Role;
import ips.clubmanagement.model.entity.Schedule;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.ScheduleCreator;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class CreateTeam implements Command<Team> {

    private ScheduleGateway schGtw = Factories.persistence.createScheduleGateway();
    private TeamGateway teamGtw = Factories.persistence.createTeamGateway();
    private ScheduleService scheduleService = Factories.service.createScheduleService();
    private EmployeeGateway employeeGateway = Factories.persistence.createEmployeeGateway();
    private FacilityGateway facilityGateway = Factories.persistence.createFacilityGateway();


    private final String teamName;
    private final List<Integer> employeeIds;
    private final List<Facility> facilities;

    public CreateTeam(String teamName, List<Integer> employeeIds, List<Facility> facilities) {
        this(teamName, employeeIds, facilities,
                Factories.persistence.createScheduleGateway(),
                Factories.persistence.createTeamGateway(),
                Factories.service.createScheduleService(),
                Factories.persistence.createEmployeeGateway(),
                Factories.persistence.createFacilityGateway());
    }

    // For testing...
    protected CreateTeam(String teamName, List<Integer> employeeIds, List<Facility> facilities,
                         ScheduleGateway schGtw, TeamGateway teamGtw, ScheduleService scheduleService,
                         EmployeeGateway employeeGateway, FacilityGateway facilityGateway) {

        var facilitiesUnique = new HashSet<>(facilities).stream().toList();
        var employeeIdsUnique = new HashSet<>(employeeIds).stream().toList();

        if(teamName.isBlank()) throw new BusinessException("El nombre de equipo no puede estar en blanco");
        if(employeeIdsUnique.size() < Team.MIN_EMPLOYEES)
            throw new BusinessException("Un equipo debe contener al menos " +Team.MIN_EMPLOYEES + " empleados");
        if(facilitiesUnique.size() < Team.MIN_FACILITIES)
            throw new BusinessException("Un equipo debe gestionar al menos " + Team.MIN_FACILITIES + " instalaciones");

        this.teamName = teamName;
        this.employeeIds = employeeIdsUnique;
        this.facilities = facilitiesUnique;
        this.schGtw = schGtw;
        this.teamGtw = teamGtw;
        this.scheduleService = scheduleService;
        this.employeeGateway = employeeGateway;
        this.facilityGateway = facilityGateway;
    }

    private void checkEmployeesAreTeamless(Connection conn) throws PersistenceException {
        Set<Integer> teamlessEmployeeIds = this.employeeGateway
                .findWithoutTeam(true, conn)
                .stream()
                .filter(dto -> !Role.TRAINER.name().equals(dto.role()))
                .map(EmployeeDto::id)
                .collect(Collectors.toSet());

        for (Integer empId : this.employeeIds) {
            if (!teamlessEmployeeIds.contains(empId)) {
                throw new BusinessException(
                        "Solo puede formarse un equipo a partir de empleados sin equipo asignado. No se admiten entrenadores."
                );
            }
        }
    }

    @Override
    public Team execute(Connection conn) throws PersistenceException {
        checkEmployeesAreTeamless(conn);
        checkFacilityLimit(conn);

        List<Schedule> teamSchedule = schGtw
                .findByEmployeeIds(employeeIds, conn)
                .stream().map(
                        dto -> ScheduleCreator.createSchedule(dto, null)
                ).toList();
        // Throws exception if not suitable
        scheduleService.checkWorkCoverage(teamSchedule);

        var facilityIds = this.facilities.stream().map(Facility::getId).toList();
        int teamId = teamGtw.insert(new TeamDtoBuilder().withName(teamName).build(), conn);
        if(!teamGtw.updateEmployees(teamId, employeeIds, conn))
            throw new BusinessException("No se pudieron actualizar los empleados del equipo");
        if(!teamGtw.updateFacilities(teamId, facilityIds, conn))
            throw new BusinessException("No se pudieron actualizar las instalaciones del equipo");
        return new TeamBuilder().withName(teamName).withId(teamId).build();
    }

    private void checkFacilityLimit(Connection conn) throws PersistenceException {
        var dtosByTeam = this.facilityGateway.facilitiesByTeam(conn);
        var selectedByTeam = this.facilities
            .stream()
            .collect(Collectors.groupingBy(f -> f.getTeam().getId()));
        for(var entry : selectedByTeam.entrySet()) {
            int nSelected = entry.getValue().size();
            int nTotal = dtosByTeam.get(entry.getKey()).size();
            if((nTotal - nSelected) < Team.MIN_FACILITIES)
                throw new BusinessException(
                        String.format("Esta asignación dejaría al equipo %d con un número de" +
                                " instalaciones inferior al mínimo (%d)",
                                entry.getKey(), Team.MIN_FACILITIES)
                );
        }
    }
}
