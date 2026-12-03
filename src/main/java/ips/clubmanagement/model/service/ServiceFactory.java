package ips.clubmanagement.model.service;

import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.employee.EmployeeService;
import ips.clubmanagement.model.service.facilty.FacilityService;
import ips.clubmanagement.model.service.incident.IncidentService;
import ips.clubmanagement.model.service.income.IncomeService;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.auditing.ReservationAuditingService;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.model.service.summary.InfoSummaryService;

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
    MemberService createMemberService();
    MemberDataAuditingService createMemberDataAuditingService();

    ReceiptService createReceiptService();
    ReservationService createReservationService();
    ReceiptBatchService createReceiptBatchService();

    // HU 35924 - Compra de bonos
    VoucherService createVoucherService();

    InfoSummaryService createInfoSummaryService();

    IncomeService createIncomeService();
    ReservationAuditingService createReservationAuditingService();
    RentalService createRentalService();
}
