package ips.clubmanagement.db.tdg;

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
