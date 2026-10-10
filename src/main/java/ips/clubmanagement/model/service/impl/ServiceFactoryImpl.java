package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.model.service.EmployeeService;
import ips.clubmanagement.model.service.FacilityService;
import ips.clubmanagement.model.service.ServiceFactory;
import ips.clubmanagement.model.service.TeamService;

public class ServiceFactoryImpl implements ServiceFactory {

    private final static ServiceFactory INSTANCE = new ServiceFactoryImpl();
    private final EmployeeService employeeService;
    private final FacilityService facilityService;

    private ServiceFactoryImpl() {
        this.employeeService = new EmployeeServiceImpl();
        this.facilityService = new FacilityServiceImpl();
    }

    public static ServiceFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public EmployeeService createEmployeeService() {
        return this.employeeService;
    }

    @Override
    public TeamService createTeamService() {
        return null;
    }

    @Override
    public FacilityService createFacilityService() {
        return this.facilityService;
    }
}
