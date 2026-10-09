package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.tdg.*;

public class GatewayFactoryImpl implements GatewayFactory {

    private final static GatewayFactory INSTANCE = new GatewayFactoryImpl();
    private final TeamGateway teamGateway;
    private final EmployeeGateway employeeGateway;
    private final ScheduleGateway scheduleGateway;
    private final FacilityGateway facilityGateway;

    private GatewayFactoryImpl(){
        this.teamGateway = new TeamGatewayImpl();
        this.employeeGateway = new EmployeeGatewayImpl();
        this.scheduleGateway = new ScheduleGatewayImpl();
        this.facilityGateway = new FacilityGatewayImpl();
    }

    public static GatewayFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public EmployeeGateway createEmployeeGateway() {
        return this.employeeGateway;
    }

    @Override
    public TeamGateway createTeamGateway() {
        return this.teamGateway;
    }

    @Override
    public ScheduleGateway createScheduleGateway() {
        return this.scheduleGateway;
    }

    @Override
    public FacilityGateway createFacilityGateway() {
        return this.facilityGateway;
    }
}
