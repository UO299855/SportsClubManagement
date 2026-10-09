package ips.clubmanagement.model.service;

public interface ServiceFactory {

    EmployeeService createEmployeeService();
    TeamService createTeamService();
    FacilityService createFacilityService();
}
