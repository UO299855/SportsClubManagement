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
import ips.clubmanagement.model.service.income.IncomeService;
import ips.clubmanagement.model.service.income.impl.IncomeServiceImpl;
import ips.clubmanagement.model.service.leave_request.LeaveRequestService;
import ips.clubmanagement.model.service.leave_request.impl.LeaveRequestServiceImpl;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.impl.MemberServiceImpl;
import ips.clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import ips.clubmanagement.model.service.member.auditing.impl.MemberDataAuditingServiceImpl;
import ips.clubmanagement.model.service.notification.NotificationService;
import ips.clubmanagement.model.service.notification.impl.NotificationServiceImpl;
import ips.clubmanagement.model.service.receipt.ReceiptBatchService;
import ips.clubmanagement.model.service.receipt.ReceiptService;
import ips.clubmanagement.model.service.receipt.impl.ReceiptBatchServiceImpl;
import ips.clubmanagement.model.service.receipt.impl.ReceiptServiceImpl;
import ips.clubmanagement.model.service.rental.RentalService;
import ips.clubmanagement.model.service.rental.impl.RentalServiceImpl;
import ips.clubmanagement.model.service.reservation.ReservationService;
import ips.clubmanagement.model.service.reservation.auditing.ReservationAuditingService;
import ips.clubmanagement.model.service.reservation.auditing.impl.ReservationAuditingServiceImpl;
import ips.clubmanagement.model.service.reservation.impl.ReservationServiceImpl;
import ips.clubmanagement.model.service.schedule.ScheduleService;
import ips.clubmanagement.model.service.schedule.impl.ScheduleServiceImpl;
import ips.clubmanagement.model.service.summary.InfoSummaryService;
import ips.clubmanagement.model.service.summary.impl.InfoSummaryServiceImpl;
import ips.clubmanagement.model.service.swimmingpool.PoolMonitorService;
import ips.clubmanagement.model.service.swimmingpool.impl.PoolMonitorServiceImpl;
import ips.clubmanagement.model.service.team.TeamService;
import ips.clubmanagement.model.service.team.impl.TeamServiceImpl;
import ips.clubmanagement.model.service.voucher.VoucherService;
import ips.clubmanagement.model.service.voucher.impl.VoucherServiceImpl;

public class ServiceFactoryImpl implements ServiceFactory {

    private static final ServiceFactory INSTANCE =
            new ServiceFactoryImpl();

    private final ScheduleService scheduleService =
            new ScheduleServiceImpl();

    private final CourseService courseService =
            new CourseServiceImpl();

    private final EmployeeService employeeService =
            new EmployeeServiceImpl();

    private final FacilityService facilityService =
            new FacilityServiceImpl();

    private final TeamService teamService =
            new TeamServiceImpl();

    private final IncidentService incidentService =
            new IncidentServiceImpl();

    private final PoolMonitorService poolMonitorService =
            new PoolMonitorServiceImpl();

    private final LeaveRequestService leaveRequestService =
            new LeaveRequestServiceImpl();

    private final NotificationService notificationService =
            new NotificationServiceImpl();

    private final MemberService memberService =
            new MemberServiceImpl();

    private final MemberDataAuditingService memberDataAuditingService =
            new MemberDataAuditingServiceImpl();

    private final ReceiptService receiptService =
            new ReceiptServiceImpl();

    private final ReservationService reservationService =
            new ReservationServiceImpl();

    private final ReceiptBatchService receiptBatchService =
            new ReceiptBatchServiceImpl();

    // HU 35924 - Compra de bonos
    private final VoucherService voucherService =
            new VoucherServiceImpl();

    private final InfoSummaryService infoSummaryService =
            new InfoSummaryServiceImpl();

    private final IncomeService incomeService =
            new IncomeServiceImpl();

    private final ReservationAuditingService reservationAuditingService=
            new ReservationAuditingServiceImpl();

    private final RentalService rentalService =
            new RentalServiceImpl();

    private ServiceFactoryImpl() {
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
    public MemberDataAuditingService createMemberDataAuditingService() {
        return this.memberDataAuditingService;
    }

    @Override
    public ReceiptService createReceiptService() {
        return this.receiptService;
    }

    @Override
    public ReceiptBatchService createReceiptBatchService() {
        return this.receiptBatchService;
    }

    @Override
    public ReservationService createReservationService() {
        return this.reservationService;
    }

    @Override
    public VoucherService createVoucherService() {
        return this.voucherService;
    }

    @Override
    public InfoSummaryService createInfoSummaryService() {
        return this.infoSummaryService;
    }

    @Override
    public IncomeService createIncomeService() {
        return this.incomeService;
    }

    @Override
    public ReservationAuditingService createReservationAuditingService() {
        return this.reservationAuditingService;
    }

    @Override
    public RentalService createRentalService() {
        return this.rentalService;
    }
}
