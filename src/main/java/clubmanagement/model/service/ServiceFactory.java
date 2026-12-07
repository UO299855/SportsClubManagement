package clubmanagement.model.service;

import clubmanagement.model.service.auth.AuthService;
import clubmanagement.model.service.course.CourseService;
import clubmanagement.model.service.employee.EmployeeService;
import clubmanagement.model.service.facilty.FacilityService;
import clubmanagement.model.service.incident.IncidentService;
import clubmanagement.model.service.income.IncomeService;
import clubmanagement.model.service.leave_request.LeaveRequestService;
import clubmanagement.model.service.member.MemberService;
import clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import clubmanagement.model.service.notification.NotificationService;
import clubmanagement.model.service.receipt.ReceiptBatchService;
import clubmanagement.model.service.receipt.ReceiptService;
import clubmanagement.model.service.rental.RentalService;
import clubmanagement.model.service.reservation.ReservationService;
import clubmanagement.model.service.reservation.auditing.ReservationAuditingService;
import clubmanagement.model.service.schedule.ScheduleService;
import clubmanagement.model.service.swimmingpool.PoolMonitorService;
import clubmanagement.model.service.team.TeamService;
import clubmanagement.model.service.voucher.VoucherService;
import clubmanagement.model.service.summary.InfoSummaryService;

public interface ServiceFactory {
    AuthService createAuthService();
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
