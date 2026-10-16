package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.tdg.*;

public class GatewayFactoryImpl implements GatewayFactory {

    private final static GatewayFactory INSTANCE = new GatewayFactoryImpl();
    private final TeamGateway teamGateway;
    private final EmployeeGateway employeeGateway;
    private final ScheduleGateway scheduleGateway;
    private final FacilityGateway facilityGateway;
    private final IncidentGateway incidentGateway;
    private final IncidentCommentGateway incidentCommentGateway;
    private final IncidentHistoryGateway incidentHistoryGateway;
    private final WaterMeasurementGateway waterMeasurementGateway;
    private final LeaveRequestGateway leaveRequestGateway;

    private GatewayFactoryImpl(){
        this.teamGateway = new TeamGatewayImpl();
        this.employeeGateway = new EmployeeGatewayImpl();
        this.scheduleGateway = new ScheduleGatewayImpl();
        this.facilityGateway = new FacilityGatewayImpl();
        this.incidentGateway = new IncidentGatewayImpl();
        this.incidentCommentGateway = new IncidentCommentGatewayImpl();
        this.incidentHistoryGateway = new IncidentHistoryGatewayImpl();
        this.waterMeasurementGateway = new WaterMeasurementGatewayImpl();
        this.leaveRequestGateway = new LeaveRequestGatewayImpl();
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

    @Override
    public IncidentGateway createIncidentGateway() {
        return this.incidentGateway;
    }

    @Override
    public IncidentCommentGateway createIncidentCommentGateway() {
        return this.incidentCommentGateway;
    }

    @Override
    public IncidentHistoryGateway createIncidentHistoryGateway() {
        return this.incidentHistoryGateway;
    }

    @Override
    public WaterMeasurementGateway createWaterMeasurementGateway() {
        return this.waterMeasurementGateway;
    }

    @Override
    public LeaveRequestGateway createLeaveRequestGateway() {
        return this.leaveRequestGateway;
    }
}
