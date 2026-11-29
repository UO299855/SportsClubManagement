package ips.clubmanagement.db.tdg;

import ips.clubmanagement.db.tdg.bank_file.BankFileGateway;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import ips.clubmanagement.db.tdg.employee.EmployeeGateway;
import ips.clubmanagement.db.tdg.facility.FacilityGateway;
import ips.clubmanagement.db.tdg.incident.IncidentCommentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentGateway;
import ips.clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import ips.clubmanagement.db.tdg.incident.RepairOrderGateway;
import ips.clubmanagement.db.tdg.income.IncomeGateway;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.notification.NotificationGateway;
import ips.clubmanagement.db.tdg.receipt.ReceiptGateway;
import ips.clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway;
import ips.clubmanagement.db.tdg.rental.ExternalCustomerGateway;
import ips.clubmanagement.db.tdg.rental.FacilityRentalGateway;
import ips.clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationGateway;
import ips.clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import ips.clubmanagement.db.tdg.schedule.ScheduleGateway;
import ips.clubmanagement.db.tdg.team.TeamGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import ips.clubmanagement.db.tdg.voucher.VoucherUseGateway;
import ips.clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;

public interface GatewayFactory {

    CourseGateway createCourseGateway();

    EmployeeGateway createEmployeeGateway();

    TeamGateway createTeamGateway();

    ScheduleGateway createScheduleGateway();

    FacilityGateway createFacilityGateway();

    IncidentGateway createIncidentGateway();

    RepairOrderGateway createRepairOrderGateway();

    IncidentCommentGateway createIncidentCommentGateway();

    IncidentHistoryGateway createIncidentHistoryGateway();

    WaterMeasurementGateway createWaterMeasurementGateway();

    LeaveRequestGateway createLeaveRequestGateway();

    NotificationGateway createNotificationGateway();

    MemberGateway createMemberGateway();

    VoucherTypeGateway createVoucherTypeGateway();

    VoucherPurchaseGateway createVoucherPurchaseGateway();

    VoucherGateway createVoucherGateway();

    VoucherUseGateway createVoucherUseGateway();

    ReceiptGateway createReceiptGateway();

    ReceiptCourseGateway createReceiptCourseGateway();

    RetroactiveFeeGateway createRetroactiveFeeGateway();

    ReceiptBatchGateway createReceiptBatchGateway();

    BankFileGateway createBankFileGateway();

    InscriptionGateway createInscriptionGateway();

    CourseWaitingListGateway createCourseWaitingListGateway();

    ReservationGateway createReservationGateway();

    ReservationCancellationGateway createReservationCancellationGateway();

    ExternalCustomerGateway createExternalCustomerGateway();

    FacilityRentalGateway createFacilityRentalGateway();

    IncomeGateway createIncomeGateway();
}
