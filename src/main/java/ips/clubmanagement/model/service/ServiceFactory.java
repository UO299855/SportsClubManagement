package ips.clubmanagement.model.service;

import ips.clubmanagement.model.entity.WaterMeasurement;
import ips.clubmanagement.model.service.incident.IncidentService;

public interface ServiceFactory {

    IncidentService forIncident();

    FacilityService createFacilityService();

    TeamService createTeamService();

    EmployeeService createEmployeeService();

    PoolMonitorService createPoolMonitor();

    ScheduleService createScheduleService();

    WaterMeasurementService createWaterMeasurementService();
}