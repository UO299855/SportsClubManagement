package ips.clubmanagement.model.service;

import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.voucher.VoucherService;

public interface ServiceFactory {

    CourseService createCourseService();

    IncidentService forIncident();

    FacilityService createFacilityService();

    TeamService createTeamService();

    EmployeeService createEmployeeService();

    PoolMonitorService createPoolMonitor();

    ScheduleService createScheduleService();

    LeaveRequestService createLeaveRequestService();

    NotificationService createNotificationService();

    // HU 35924 - Comprar bonos
    VoucherService createVoucherService();
}
