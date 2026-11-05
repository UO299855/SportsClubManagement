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

    /**
     * Conjunto de inscripciones de un mismo socio y mes que todavía no tienen recibo.
     * El recibo resultante incluirá todos los cursillos del grupo.
     */
    record PendingReceipt(
            String key,
            List<Integer> inscriptionIds,
            Integer memberId,
            String memberName,
            List<CourseOption> courses,
            LocalDate valueDate,
            double amount
    ) {
        public String concept() {
            return courses.stream()
                    .map(CourseOption::name)
                    .reduce((left, right) -> left + ", " + right)
                    .orElse("");
        }

        public Integer inscriptionId() {
            return inscriptionIds.isEmpty() ? null : inscriptionIds.get(0);
        }

        public Integer courseId() {
            return courses.isEmpty() ? null : courses.get(0).id();
        }

        public String courseName() {
            return concept();
        }

        public LocalDate inscriptionDate() {
            return valueDate;
        }
    }

    record ReceiptView(
            Integer id,
            Integer memberId,
            String memberName,
            List<Integer> courseIds,
            String concept,
            LocalDate emissionDate,
            LocalDate valueDate,
            double amount,
            ReceiptStatus status
    ) {
        public Integer courseId() {
            return courseIds.isEmpty() ? null : courseIds.get(0);
        }

        public String courseName() {
            return concept;
        }
    }

    List<MemberOption> findAllMembers();

    List<CourseOption> findAllCourses();

    List<YearMonth> findPendingMonths();

    List<PendingReceipt> findPendingReceipts(Integer memberId, YearMonth month, Integer courseId);

    int generateReceipts(List<Integer> inscriptionIds);

    List<YearMonth> findReceiptMonths();

    List<ReceiptView> findReceipts(Integer memberId, YearMonth month, Integer courseId, ReceiptStatus status);
}
