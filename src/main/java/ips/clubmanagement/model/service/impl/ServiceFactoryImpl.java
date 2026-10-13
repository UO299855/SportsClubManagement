package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.FacilityService;
import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.TeamService;
import ips.clubmanagement.model.service.employee.impl.EmployeeServiceImpl;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.ScheduleService;
import ips.clubmanagement.model.service.incident.impl.IncidentServiceImpl;

public class ServiceFactoryImpl implements ServiceFactory {

    private static final ServiceFactory INSTANCE =
            new ServiceFactoryImpl();

    private final EmployeeService employeeService;
    private final FacilityService facilityService;
    private final TeamService teamService;
    private final IncidentService incidentService;
    private final ScheduleService scheduleService;

    private ServiceFactoryImpl() {
        this.employeeService =
                new EmployeeServiceImpl();

        this.facilityService =
                new FacilityServiceImpl();

        this.teamService =
                new TeamServiceImpl();

        this.incidentService =
                new IncidentServiceImpl();

        this.scheduleService =
                new ScheduleServiceImpl();
    }

    public static ServiceFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public EmployeeService createEmployeeService() {
        return this.employeeService;
    }

    @Override
    public FacilityService createFacilityService() {
        return this.facilityService;
    }

    @Override
    public TeamService createTeamService() {
        return this.teamService;
    }

    @Override
    public ScheduleService createScheduleService() {
        return this.scheduleService;
    }

    @Override
    public IncidentService forIncident() {
        return this.incidentService;
    }
}
