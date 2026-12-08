package clubmanagement.db.tdg;

import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.bank_file.BankFileGateway;
import clubmanagement.db.tdg.course.CourseGateway;
import clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import clubmanagement.db.tdg.employee.EmployeeGateway;
import clubmanagement.db.tdg.facility.FacilityGateway;
import clubmanagement.db.tdg.incident.IncidentCommentGateway;
import clubmanagement.db.tdg.incident.IncidentGateway;
import clubmanagement.db.tdg.incident.IncidentHistoryGateway;
import clubmanagement.db.tdg.incident.RepairOrderGateway;
import clubmanagement.db.tdg.income.IncomeGateway;
import clubmanagement.db.tdg.inscription.InscriptionGateway;
import clubmanagement.db.tdg.leave_request.LeaveRequestGateway;
import clubmanagement.db.tdg.member.MemberGateway;
import clubmanagement.db.tdg.notification.NotificationGateway;
import clubmanagement.db.tdg.receipt.ReceiptGateway;
import clubmanagement.db.tdg.receipt_batch.ReceiptBatchGateway;
import clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway;
import clubmanagement.db.tdg.rental.ExternalCustomerGateway;
import clubmanagement.db.tdg.rental.FacilityRentalGateway;
import clubmanagement.db.tdg.retroactive_fee.RetroactiveFeeGateway;
import clubmanagement.db.tdg.reservation.ReservationGateway;
import clubmanagement.db.tdg.reservation.ReservationCancellationGateway;
import clubmanagement.db.tdg.schedule.ScheduleGateway;
import clubmanagement.db.tdg.team.TeamGateway;
import clubmanagement.db.tdg.voucher.VoucherGateway;
import clubmanagement.db.tdg.voucher.VoucherPurchaseGateway;
import clubmanagement.db.tdg.voucher.VoucherTypeGateway;
import clubmanagement.db.tdg.voucher.VoucherUseGateway;
import clubmanagement.db.tdg.water_measurement.WaterMeasurementGateway;

public interface GatewayFactory {

    AppUserGateway createAppUserGateway();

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
