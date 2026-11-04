package ips.clubmanagement.model.service.impl;

import ips.clubmanagement.model.service.ServiceFactory;

import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.impl.CourseServiceImpl;

import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.employee.impl.EmployeeServiceImpl;

import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.facilty.impl.FacilityServiceImpl;

import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.incident.impl.IncidentServiceImpl;

import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.leave_request.impl.LeaveRequestServiceImpl;

import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.impl.MemberServiceImpl;

import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.model.service.notification.impl.NotificationServiceImpl;

import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.impl.ReceiptServiceImpl;

import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.schedule.impl.ScheduleServiceImpl;

import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.model.service.swimmingpool.impl.PoolMonitorServiceImpl;

import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.team.impl.TeamServiceImpl;

import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.model.service.voucher.impl.VoucherServiceImpl;

public class ServiceFactoryImpl implements ServiceFactory {

    private static final ServiceFactory INSTANCE =
            new ServiceFactoryImpl();

    private final ScheduleService scheduleService;
    private final CourseService courseService;
    private final EmployeeService employeeService;
    private final FacilityService facilityService;
    private final TeamService teamService;
    private final IncidentService incidentService;
    private final PoolMonitorService poolMonitorService;
    private final LeaveRequestService leaveRequestService;
    private final NotificationService notificationService;
    private final MemberService memberService;
    private final ReceiptService receiptService;

    // HU 35924
    private final VoucherService voucherService;

    private ServiceFactoryImpl() {

        this.courseService = new CourseServiceImpl();
        this.employeeService = new EmployeeServiceImpl();
        this.facilityService = new FacilityServiceImpl();
        this.scheduleService = new ScheduleServiceImpl();
        this.teamService = new TeamServiceImpl();
        this.incidentService = new IncidentServiceImpl();
        this.poolMonitorService = new PoolMonitorServiceImpl();
        this.leaveRequestService = new LeaveRequestServiceImpl();
        this.notificationService = new NotificationServiceImpl();

        // Funcionalidades integradas desde main
        this.memberService = new MemberServiceImpl();
        this.receiptService = new ReceiptServiceImpl();

        // HU 35924
        this.voucherService = new VoucherServiceImpl();
    }

    public static ServiceFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public CourseService createCourseService() {
        return this.courseService;
    }

    @Override
    public EmployeeService createEmployeeService() {
        return this.employeeService;
    }

    @Override
    public PoolMonitorService createPoolMonitor() {
        return this.poolMonitorService;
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
    public LeaveRequestService createLeaveRequestService() {
        return this.leaveRequestService;
    }

    @Override
    public IncidentService forIncident() {
        return this.incidentService;
    }

    @Override
    public NotificationService createNotificationService() {
        return this.notificationService;
    }

    @Override
    public MemberService createMemberService() {
        return this.memberService;
    }

    @Override
    public ReceiptService createReceiptService() {
        return this.receiptService;
    }

    @Override
    public VoucherService createVoucherService() {
        return this.voucherService;
    }
}
