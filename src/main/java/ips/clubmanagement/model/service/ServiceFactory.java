package ips.clubmanagement.model.service;

import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.incident.IncidentService;

public interface ServiceFactory {

    IncidentService forIncident();

    EmployeeService createEmployeeService();

    FacilityService createFacilityService();

    TeamService createTeamService();

    ScheduleService createScheduleService();
}