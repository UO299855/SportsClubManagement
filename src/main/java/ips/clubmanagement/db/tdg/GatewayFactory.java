package ips.clubmanagement.db.tdg;

public interface GatewayFactory {

    EmployeeGateway createEmployeeGateway();
    TeamGateway createTeamGateway();
    ScheduleGateway createScheduleGateway();
    FacilityGateway createFacilityGateway();
}
