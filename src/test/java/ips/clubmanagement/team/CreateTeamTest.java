package ips.clubmanagement.team;

import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.team.TeamGateway;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Facility;
import ips.clubmanagement.model.entity.Team;
import ips.clubmanagement.model.entity.creation.TeamBuilder;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.team.impl.command.CreateTeam;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CreateTeamTest {

    private static class CreateTeamFixture extends CreateTeam {
        CreateTeamFixture(String name, List<Integer> ids, List<Facility> facilities,
                          ScheduleGateway schGtw, TeamGateway teamGtw, ScheduleService scheduleService,
                          EmployeeGateway employeeGateway, FacilityGateway facilityGateway) {
            super(name, ids, facilities, schGtw, teamGtw, scheduleService,
                    employeeGateway, facilityGateway);
        }
    }

    private final Connection conn = mock(Connection.class);
    private ScheduleGateway schGtw;
    private TeamGateway teamGtw;
    private ScheduleService scheduleService;
    private EmployeeGateway employeeGateway;
    private FacilityGateway facilityGateway;

    @BeforeEach
    void setUp() throws Exception {
        schGtw = mock(ScheduleGateway.class);
        teamGtw = mock(TeamGateway.class);
        scheduleService = mock(ScheduleService.class);
        employeeGateway = mock(EmployeeGateway.class);
        facilityGateway = mock(FacilityGateway.class);

        when(teamGtw.insert(any(), any())).thenReturn(10);
        when(teamGtw.updateEmployees(anyInt(), anyList(), any())).thenReturn(true);
        when(teamGtw.updateFacilities(anyInt(), anyList(), any())).thenReturn(true);

        doReturn(List.of(employee(1), employee(2)))
                .when(employeeGateway).findWithoutTeam(eq(true), any());
        doReturn(Map.of(1, List.of("f1", "f2")))
                .when(facilityGateway).facilitiesByTeam(any());
    }

    private EmployeeDto employee(int id) {
        EmployeeDto dto = mock(EmployeeDto.class);
        when(dto.id()).thenReturn(id);
        return dto;
    }

    private Facility facility(int id, int teamId) {
        Facility facility = mock(Facility.class);
        when(facility.getId()).thenReturn(id);
        when(facility.getTeam()).thenReturn(
                new TeamBuilder().withName("Equipo " + teamId).withId(teamId).build());
        return facility;
    }

    private CreateTeam command(String name, List<Integer> employeeIds, List<Facility> facilities) {
        return new CreateTeamFixture(name, employeeIds, facilities,
                schGtw, teamGtw, scheduleService, employeeGateway, facilityGateway);
    }

    @Test
    void minimumsAreTwoEmployeesAndOneFacility() {
        assertEquals(2, Team.MIN_EMPLOYEES);
        assertEquals(1, Team.MIN_FACILITIES);
    }

    @Test
    void rejectsBlankName() {
        assertThrows(BusinessException.class,
                () -> command(" ", List.of(1, 2), List.of(facility(10, 1))));
    }

    @Test
    void rejectsFewerThanTwoEmployees() {
        assertThrows(BusinessException.class,
                () -> command("Norte", List.of(1), List.of(facility(10, 1))));
    }

    @Test
    void rejectsDuplicatedEmployeeIdsThatWouldLeaveOneEmployee() {
        assertThrows(BusinessException.class,
                () -> command("Norte", List.of(1, 1), List.of(facility(10, 1))));
    }

    @Test
    void rejectsTeamWithoutFacilities() {
        assertThrows(BusinessException.class,
                () -> command("Norte", List.of(1, 2), List.of()));
    }

    @Test
    void createsTeamWhenEmployeesAreTeamlessAndCoverageIsOk() throws Exception {
        command("Norte", List.of(1, 2), List.of(facility(10, 1))).execute(conn);

        verify(scheduleService).checkWorkCoverage(anyList());
        verify(teamGtw).updateEmployees(10, List.of(1, 2), conn);
        verify(teamGtw).updateFacilities(10, List.of(10), conn);
    }

    @Test
    void doesNotCreateTeamWhenCoverageFails() throws Exception {
        doThrow(new BusinessException("no cubierto"))
                .when(scheduleService).checkWorkCoverage(anyList());
        CreateTeam cmd = command("Norte", List.of(1, 2), List.of(facility(10, 1)));

        assertThrows(BusinessException.class, () -> cmd.execute(conn));
        verify(teamGtw, never()).insert(any(), any());
    }

    @Test
    void rejectsEmployeeWhoAlreadyHasTeam() throws Exception {
        doReturn(List.of(employee(1)))
                .when(employeeGateway).findWithoutTeam(eq(true), any());
        CreateTeam cmd = command("Norte", List.of(1, 2), List.of(facility(10, 1)));

        assertThrows(BusinessException.class, () -> cmd.execute(conn));
        verify(teamGtw, never()).insert(any(), any());
    }

    @Test
    void rejectsTakingAllFacilitiesFromTeamThatWouldBeLeftEmpty() throws Exception {
        CreateTeam cmd = command("Norte", List.of(1, 2),
                List.of(facility(1, 1), facility(2, 1)));

        assertThrows(BusinessException.class, () -> cmd.execute(conn));
        verify(teamGtw, never()).insert(any(), any());
    }
}