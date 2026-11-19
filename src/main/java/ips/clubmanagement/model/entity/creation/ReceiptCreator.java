package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;
import ips.clubmanagement.db.tdg.receipt_course.ReceiptCourseGateway.ReceiptCourseDto;
import ips.clubmanagement.model.entity.Receipt;
import ips.clubmanagement.model.entity.ReceiptCourse;
import ips.clubmanagement.model.entity.ReceiptStatus;

import java.util.ArrayList;
import java.util.List;

public class ReceiptCreator {

    public static Receipt fromDto(ReceiptDto dto) {
        return fromDto(dto, List.of());
    }

    public static Receipt fromDto(ReceiptDto dto, List<ReceiptCourseDto> courseLines) {
        if (dto == null) {
            throw new IllegalArgumentException();
        }

        Receipt receipt = new Receipt();
        receipt.setId(dto.id());
        receipt.setMemberId(dto.memberId());
        receipt.setEmissionDate(dto.emissionDate());
        receipt.setValueDate(dto.valueDate());
        receipt.setAmount(dto.amount());
        receipt.setStatus(ReceiptStatus.valueOf(dto.status()));
        receipt.setClaimCount(dto.claimCount());
        receipt.setCourses(coursesFromDtos(courseLines));
        return receipt;
    }

    public static ReceiptCourse courseFromDto(ReceiptCourseDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException();
        }

        ReceiptCourse course = new ReceiptCourse();
        course.setId(dto.id());
        course.setReceiptId(dto.receiptId());
        course.setCourseId(dto.courseId());
        course.setAmount(dto.amount());
        return course;
    }

    private static List<ReceiptCourse> coursesFromDtos(List<ReceiptCourseDto> courseLines) {
        if (courseLines == null) {
            return new ArrayList<>();
        }
        return courseLines.stream()
                .map(ReceiptCreator::courseFromDto)
                .toList();
    }
}
