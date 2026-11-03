package ips.clubmanagement.model.service.receipt;

import ips.clubmanagement.model.entity.ReceiptStatus;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public interface ReceiptService {

    record MemberOption(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record CourseOption(Integer id, String name) {
        @Override
        public String toString() {
            return name;
        }
    }

    record PendingReceipt(
            Integer inscriptionId,
            Integer memberId,
            String memberName,
            Integer courseId,
            String courseName,
            LocalDate inscriptionDate,
            double amount
    ) {}

    record ReceiptView(
            Integer id,
            String memberName,
            String courseName,
            LocalDate emissionDate,
            LocalDate valueDate,
            double amount,
            ReceiptStatus status
    ) {}

    List<MemberOption> findAllMembers();

    List<CourseOption> findAllCourses();

    List<YearMonth> findPendingMonths();

    List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId);

    int generateReceipts(List<Integer> inscriptionIds);

    List<YearMonth> findReceiptMonths();

    List<ReceiptView> findReceipts(Integer memberId, YearMonth month, Integer courseId, ReceiptStatus status);
}
