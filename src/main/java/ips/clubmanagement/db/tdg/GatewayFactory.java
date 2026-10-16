package ips.clubmanagement.db.tdg;

import ips.clubmanagement.model.entity.WaterMeasurement;

import java.util.List;

public interface GatewayFactory {

    EmployeeGateway createEmployeeGateway();
    TeamGateway createTeamGateway();
    ScheduleGateway createScheduleGateway();
    FacilityGateway createFacilityGateway();
    IncidentGateway createIncidentGateway();
    IncidentCommentGateway createIncidentCommentGateway();
    IncidentHistoryGateway createIncidentHistoryGateway();
    WaterMeasurementGateway createWaterMeasurementGateway();
    LeaveRequestGateway createLeaveRequestGateway();
}
