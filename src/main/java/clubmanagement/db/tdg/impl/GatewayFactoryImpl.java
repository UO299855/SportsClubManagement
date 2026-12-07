package clubmanagement.db.tdg.impl;

import clubmanagement.db.tdg.GatewayFactory;

import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.app_user.impl.AppUserGatewayImpl;

import clubmanagement.db.tdg.bank_file.BankFileGateway;
import clubmanagement.db.tdg.bank_file.impl.BankFileGatewayImpl;

import clubmanagement.db.tdg.course.CourseGateway;
import clubmanagement.db.tdg.course.impl.CourseGatewayImpl;

import clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import clubmanagement.db.tdg.course_waiting_list.impl.CourseWaitingListGatewayImpl;

import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.employee.impl.EmployeeGatewayImpl;

import clubmanagement.db.tdg.facility.FacilityGateway;
import clubmanagement.db.tdg.facility.impl.FacilityGatewayImpl;

import clubmanagement.db.tdg.incident.IncidentCommentGateway;
import clubmanagement.db.tdg.incident.IncidentGateway;
import clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import clubmanagement.db.tdg.incident.RepairOrderGateway;
import clubmanagement.db.tdg.incident.impl.IncidentCommentGatewayImpl;
import clubmanagement.db.tdg.incident.impl.IncidentGatewayImpl;
import clubmanagement.db.tdg.incident.impl.IncidentHistoryGatewayImpl;
import clubmanagement.db.tdg.incident.impl.RepairOrderGatewayImpl;

import clubmanagement.db.tdg.income.IncomeGateway;
import clubmanagement.db.tdg.income.impl.IncomeGatewayImpl;
import clubmanagement.db.tdg.inscription.InscriptionGateway;
import clubmanagement.db.tdg.inscription.impl.InscriptionGatewayImpl;

import clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import clubmanagement.db.tdg.leave_request.impl.LeaveRequestGatewayImpl;

import clubmanagement.db.tdg.member.MemberGateway;
import clubmanagement.db.tdg.member.impl.MemberGatewayImpl;

import clubmanagement.db.tdg.notification.NotificationGateway;
import clubmanagement.db.tdg.notification.impl.NotificationGatewayImpl;

import clubmanagement.db.tdg.receipt.ReceiptGateway;
import clubmanagement.db.tdg.receipt.impl.ReceiptGatewayImpl;

import clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import clubmanagement.db.tdg.receipt_batch.impl.ReceiptBatchGatewayImpl;

import clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway;
import clubmanagement.db.tdg.receipt_course.impl.ReceiptCourseGatewayImpl;

import clubmanagement.db.tdg.rental.ExternalCustomerGateway;
import clubmanagement.db.tdg.rental.FacilityRentalGateway;
import clubmanagement.db.tdg.rental.impl.ExternalCustomerGatewayImpl;
import clubmanagement.db.tdg.rental.impl.FacilityRentalGatewayImpl;

import clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway;
import clubmanagement.db.tdg.retroactive_fee.impl.RetroactiveFeeGatewayImpl;

import clubmanagement.db.tdg.reservation.ReservationGateway;
import clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import clubmanagement.db.tdg.reservation.impl.ReservationCancellationGatewayImpl;
import clubmanagement.db.tdg.reservation.impl.ReservationGatewayImpl;

import clubmanagement.db.tdg.schedule.ScheduleGateway;
import clubmanagement.db.tdg.schedule.impl.ScheduleGatewayImpl;

import clubmanagement.db.tdg.team.TeamGateway;
import clubmanagement.db.tdg.team.impl.TeamGatewayImpl;

import clubmanagement.db.tdg.voucher.VoucherGateway;
import clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import clubmanagement.db.tdg.voucher.VoucherUseGateway;
import clubmanagement.db.tdg.voucher.impl.VoucherGatewayImpl;
import clubmanagement.db.tdg.voucher.impl.VoucherPurchaseGatewayImpl;
import clubmanagement.db.tdg.voucher.impl.VoucherTypeGatewayImpl;

import clubmanagement.db.tdg.voucher.impl.VoucherUseGatewayImpl;
import clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;
import clubmanagement.db.tdg.water_measurement.impl.WaterMeasurementGatewayImpl;

public class GatewayFactoryImpl implements GatewayFactory {

    private static final GatewayFactory INSTANCE =
            new GatewayFactoryImpl();

    private final AppUserGateway appUserGateway;
    private final CourseGateway courseGateway;
    private final EmployeeGateway employeeGateway;
    private final TeamGateway teamGateway;
    private final ScheduleGateway scheduleGateway;
    private final FacilityGateway facilityGateway;

    private final IncidentGateway incidentGateway;
    private final RepairOrderGateway repairOrderGateway;
    private final IncidentCommentGateway incidentCommentGateway;
    private final IncidentHistoryGateway incidentHistoryGateway;

    private final WaterMeasurementGateway waterMeasurementGateway;
    private final LeaveRequestGateway leaveRequestGateway;
    private final NotificationGateway notificationGateway;

    private final MemberGateway memberGateway;
    private final VoucherTypeGateway voucherTypeGateway;
    private final VoucherPurchaseGateway voucherPurchaseGateway;
    private final VoucherGateway voucherGateway;
    private final ReceiptGateway receiptGateway;
    private final ReceiptCourseGateway receiptCourseGateway;
    private final RetroactiveFeeGateway retroactiveFeeGateway;
    private final ReceiptBatchGateway receiptBatchGateway;
    private final BankFileGateway bankFileGateway;
    private final InscriptionGateway inscriptionGateway;
    private final CourseWaitingListGateway courseWaitingListGateway;
    private final ReservationGateway reservationGateway;
    private final ReservationCancellationGateway reservationCancellationGateway;
    private final ExternalCustomerGateway externalCustomerGateway;
    private final FacilityRentalGateway facilityRentalGateway;
    private final VoucherUseGateway voucherUseGateway;
    private final IncomeGateway incomeGateway = new IncomeGatewayImpl();

    private GatewayFactoryImpl() {

        this.appUserGateway = new AppUserGatewayImpl();
        this.courseGateway = new CourseGatewayImpl();
        this.employeeGateway = new EmployeeGatewayImpl();
        this.teamGateway = new TeamGatewayImpl();
        this.scheduleGateway = new ScheduleGatewayImpl();
        this.facilityGateway = new FacilityGatewayImpl();

        this.incidentGateway = new IncidentGatewayImpl();
        this.repairOrderGateway = new RepairOrderGatewayImpl();
        this.incidentCommentGateway = new IncidentCommentGatewayImpl();
        this.incidentHistoryGateway = new IncidentHistoryGatewayImpl();

        this.waterMeasurementGateway = new WaterMeasurementGatewayImpl();
        this.leaveRequestGateway = new LeaveRequestGatewayImpl();
        this.notificationGateway = new NotificationGatewayImpl();

        this.memberGateway = new MemberGatewayImpl();

        this.voucherTypeGateway = new VoucherTypeGatewayImpl();
        this.voucherPurchaseGateway = new VoucherPurchaseGatewayImpl();
        this.voucherGateway = new VoucherGatewayImpl();
        this.voucherUseGateway = new VoucherUseGatewayImpl();

        this.receiptGateway = new ReceiptGatewayImpl();
        this.receiptCourseGateway = new ReceiptCourseGatewayImpl();
        this.retroactiveFeeGateway = new RetroactiveFeeGatewayImpl();
        this.receiptBatchGateway = new ReceiptBatchGatewayImpl();
        this.bankFileGateway = new BankFileGatewayImpl();
        this.inscriptionGateway = new InscriptionGatewayImpl();
        this.courseWaitingListGateway = new CourseWaitingListGatewayImpl();
        this.reservationGateway = new ReservationGatewayImpl();
        this.reservationCancellationGateway = new ReservationCancellationGatewayImpl();
        this.externalCustomerGateway = new ExternalCustomerGatewayImpl();
        this.facilityRentalGateway = new FacilityRentalGatewayImpl();
    }

    public static GatewayFactory getInstance() {
        return INSTANCE;
    }

    @Override
    public AppUserGateway createAppUserGateway() {
        return appUserGateway;
    }

    @Override
    public CourseGateway createCourseGateway() {
        return courseGateway;
    }

    @Override
    public EmployeeGateway createEmployeeGateway() {
        return employeeGateway;
    }

    @Override
    public TeamGateway createTeamGateway() {
        return teamGateway;
    }

    @Override
    public ScheduleGateway createScheduleGateway() {
        return scheduleGateway;
    }

    @Override
    public FacilityGateway createFacilityGateway() {
        return facilityGateway;
    }

    @Override
    public IncidentGateway createIncidentGateway() {
        return incidentGateway;
    }

    @Override
    public RepairOrderGateway createRepairOrderGateway() {
        return repairOrderGateway;
    }

    @Override
    public IncidentCommentGateway createIncidentCommentGateway() {
        return incidentCommentGateway;
    }

    @Override
    public IncidentHistoryGateway createIncidentHistoryGateway() {
        return incidentHistoryGateway;
    }

    @Override
    public WaterMeasurementGateway createWaterMeasurementGateway() {
        return waterMeasurementGateway;
    }

    @Override
    public LeaveRequestGateway createLeaveRequestGateway() {
        return leaveRequestGateway;
    }

    @Override
    public NotificationGateway createNotificationGateway() {
        return notificationGateway;
    }

    @Override
    public MemberGateway createMemberGateway() {
        return memberGateway;
    }

    @Override
    public VoucherTypeGateway createVoucherTypeGateway() {
        return voucherTypeGateway;
    }

    @Override
    public VoucherPurchaseGateway createVoucherPurchaseGateway() {
        return voucherPurchaseGateway;
    }

    @Override
    public VoucherGateway createVoucherGateway() {
        return voucherGateway;
    }

    @Override
    public VoucherUseGateway createVoucherUseGateway() {
        return this.voucherUseGateway;
    }

    @Override
    public ReceiptGateway createReceiptGateway() {
        return receiptGateway;
    }

    @Override
    public ReceiptCourseGateway createReceiptCourseGateway() {
        return receiptCourseGateway;
    }

    @Override
    public RetroactiveFeeGateway createRetroactiveFeeGateway() {
        return retroactiveFeeGateway;
    }

    @Override
    public ReceiptBatchGateway createReceiptBatchGateway() {
        return receiptBatchGateway;
    }

    @Override
    public BankFileGateway createBankFileGateway() {
        return bankFileGateway;
    }

    @Override
    public InscriptionGateway createInscriptionGateway() {
        return inscriptionGateway;
    }

    @Override
    public CourseWaitingListGateway createCourseWaitingListGateway() {
        return courseWaitingListGateway;
    }

    @Override
    public ReservationGateway createReservationGateway() {
        return reservationGateway;
    }

    @Override
    public ReservationCancellationGateway createReservationCancellationGateway() {
        return reservationCancellationGateway;
    }

    @Override
    public ExternalCustomerGateway createExternalCustomerGateway() {
        return externalCustomerGateway;
    }

    @Override
    public FacilityRentalGateway createFacilityRentalGateway() {
        return facilityRentalGateway;
    }

    @Override
    public IncomeGateway createIncomeGateway() {
        return incomeGateway;
    }
}
