package ips.clubmanagement.db.tdg.impl;

import ips.clubmanagement.db.tdg.*;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course.impl.CourseGatewayImpl;
import ips.clubmanagement.db.tdg.GatewayFactory;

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

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.tdg.inscription.impl.InscriptionGatewayImpl;

import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.leave_request.impl.LeaveRequestGatewayImpl;

import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.member.impl.MemberGatewayImpl;

import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.db.tdg.notification.impl.NotificationGatewayImpl;

import ips.clubmanagement.db.tdg.bank_file.BankFileGateway;
import ips.clubmanagement.db.tdg.bank_file.impl.BankFileGatewayImpl;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway;
import ips.clubmanagement.db.tdg.receipt.impl.ReceiptGatewayImpl;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import ips.clubmanagement.db.tdg.receipt_batch.impl.ReceiptBatchGatewayImpl;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway;
import ips.clubmanagement.db.tdg.receipt_course.impl.ReceiptCourseGatewayImpl;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.reservation.impl.ReservationGatewayImpl;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.schedule.impl.ScheduleGatewayImpl;
import ips.clubmanagement.db.tdg.team.TeamGateway;
import ips.clubmanagement.db.tdg.team.impl.TeamGatewayImpl;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.db.tdg.voucher.impl.VoucherGatewayImpl;
import ips.clubmanagement.db.tdg.voucher.impl.VoucherPurchaseGatewayImpl;
import ips.clubmanagement.db.tdg.voucher.impl.VoucherTypeGatewayImpl;
import ips.clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;
import ips.clubmanagement.db.tdg.water_measurement.impl.WaterMeasurementGatewayImpl;

public class GatewayFactoryImpl implements GatewayFactory {

    private static final GatewayFactory INSTANCE =
            new GatewayFactoryImpl();

    // Gateways existentes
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
    private final ReceiptGateway receiptGateway;
    private final ReceiptCourseGateway receiptCourseGateway;
    private final ReceiptBatchGateway receiptBatchGateway;
    private final BankFileGateway bankFileGateway;
    private final InscriptionGateway inscriptionGateway;
    private final NotificationGateway notificationGateway;

    // Gateways HU 35924
    private final MemberGateway memberGateway;
    private final VoucherTypeGateway voucherTypeGateway;
    private final VoucherPurchaseGateway voucherPurchaseGateway;
    private final VoucherGateway voucherGateway;
    private final ReservationGateway reservationGateway;

    private GatewayFactoryImpl(){
        this.receiptGateway = new ReceiptGatewayImpl();
        this.receiptCourseGateway = new ReceiptCourseGatewayImpl();
        this.receiptBatchGateway = new ReceiptBatchGatewayImpl();
        this.bankFileGateway = new BankFileGatewayImpl();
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
        this.inscriptionGateway = new InscriptionGatewayImpl();
        this.notificationGateway = new NotificationGatewayImpl();

        // Gateways HU 35924
        this.memberGateway = new MemberGatewayImpl();
        this.voucherTypeGateway = new VoucherTypeGatewayImpl();
        this.voucherPurchaseGateway = new VoucherPurchaseGatewayImpl();
        this.voucherGateway = new VoucherGatewayImpl();

        this.reservationGateway = new ReservationGatewayImpl();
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

    // HU 35924 - COMPRAR BONOS

    @Override
    public MemberGateway createMemberGateway() {
        return this.memberGateway;
    }

    @Override
    public VoucherTypeGateway createVoucherTypeGateway() {
        return this.voucherTypeGateway;
    }

    @Override
    public VoucherPurchaseGateway createVoucherPurchaseGateway() {
        return this.voucherPurchaseGateway;
    }

    @Override
    public VoucherGateway createVoucherGateway() {
        return this.voucherGateway;
    }

    @Override
    public ReceiptGateway createReceiptGateway() {return this.receiptGateway;}

    @Override
    public ReceiptCourseGateway createReceiptCourseGateway() {return this.receiptCourseGateway;}

    @Override
    public ReceiptBatchGateway createReceiptBatchGateway() {return this.receiptBatchGateway;}

    @Override
    public BankFileGateway createBankFileGateway() {return this.bankFileGateway;}

    @Override
    public InscriptionGateway createInscriptionGateway() {return this.inscriptionGateway;}

    @Override
    public ReservationGateway createReservationGateway() {
        return this.reservationGateway;
    }
}
