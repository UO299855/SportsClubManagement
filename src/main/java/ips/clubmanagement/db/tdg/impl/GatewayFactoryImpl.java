package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.tdg.*;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course.impl.CourseGatewayImpl;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.employee.impl.EmployeeGatewayImpl;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.facility.impl.FacilityGatewayImpl;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.db.tdg.incident.impl.IncidentCommentGatewayImpl;
import ips.clubmanagement.db.tdg.incident.impl.IncidentGatewayImpl;
import ips.clubmanagement.db.tdg.incident.impl.IncidentHistoryGatewayImpl;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.leave_request.impl.LeaveRequestGatewayImpl;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.db.tdg.notification.impl.NotificationGatewayImpl;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.impl.ScheduleGatewayImpl;
import ips.clubmanagement.db.tdg.team.TeamGateway;
import ips.clubmanagement.db.tdg.team.impl.TeamGatewayImpl;
import ips.clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;
import ips.clubmanagement.db.tdg.water_measurement.impl.WaterMeasurementGatewayImpl;

public class GatewayFactoryImpl implements GatewayFactory {

    private final static GatewayFactory INSTANCE = new GatewayFactoryImpl();
    private final TeamGateway teamGateway;
    private final CourseGateway courseGateway;
    private final EmployeeGateway employeeGateway;
    private final ScheduleGateway scheduleGateway;
    private final FacilityGateway facilityGateway;
    private final IncidentGateway incidentGateway;
    private final IncidentCommentGateway incidentCommentGateway;
    private final IncidentHistoryGateway incidentHistoryGateway;
    private final WaterMeasurementGateway waterMeasurementGateway;
    private final LeaveRequestGateway leaveRequestGateway;
    private final NotificationGateway notificationGateway;

    private GatewayFactoryImpl(){
        this.courseGateway = new CourseGatewayImpl();
        this.teamGateway = new TeamGatewayImpl();
        this.employeeGateway = new EmployeeGatewayImpl();
        this.scheduleGateway = new ScheduleGatewayImpl();
        this.facilityGateway = new FacilityGatewayImpl();
        this.incidentGateway = new IncidentGatewayImpl();
        this.incidentCommentGateway = new IncidentCommentGatewayImpl();
        this.incidentHistoryGateway = new IncidentHistoryGatewayImpl();
        this.waterMeasurementGateway = new WaterMeasurementGatewayImpl();
        this.leaveRequestGateway = new LeaveRequestGatewayImpl();
        this.notificationGateway = new NotificationGatewayImpl();
    }

    public static GatewayFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public CourseGateway createCourseGateway() {
        return this.courseGateway;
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

    @Override
    public NotificationGateway createNotificationGateway() {
        return this.notificationGateway;
    }

}
