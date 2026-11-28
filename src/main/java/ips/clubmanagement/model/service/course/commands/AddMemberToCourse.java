package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.db.tdg.course.CourseGateway.CourseSummaryDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.time.DayOfWeek;
import java.time.LocalDate;

public class AddMemberToCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;

    public AddMemberToCourse(int courseId, int memberId) {
        this.courseId = courseId;
        this.memberId = memberId;
    }

    @Override
    public Void execute(Connection conn) {
        CourseDto course = CourseInscriptionPeriod.lockCourse(courseId, conn);
        if (Factories.persistence.createMemberGateway().findById(memberId, conn)
                .filter(member -> Boolean.TRUE.equals(member.isActive())).isEmpty()) {
            throw new BusinessException("El socio seleccionado no existe.");
        }
        InscriptionGateway gateway = Factories.persistence.createInscriptionGateway();
        CourseWaitingListGateway waitingList = Factories.persistence.createCourseWaitingListGateway();
        boolean enrolled = gateway.findByCourse(courseId, conn).stream()
                .anyMatch(inscription -> inscription.memberId() == memberId);
        boolean waiting = waitingList.findWaitingList(courseId, conn).stream()
                .anyMatch(member -> member.memberId() == memberId);
        if (enrolled || waiting) {
            throw new BusinessException("El socio ya está inscrito o en la lista de espera del cursillo.");
        }
        validateSchedule(course, conn);
        RemoveMemberFromCourse.fillAvailablePlaces(courseId, course, conn);
        if (CourseInscriptionPeriod.availablePlaces(courseId, course, conn) > 0) {
            CourseInscriptionPeriod.enroll(courseId, memberId, conn);
        } else {
            waitingList.insertWaitingMember(courseId, memberId, conn);
        }
        return null;
    }

    private void validateSchedule(CourseDto course, Connection conn) {
        CourseGateway courses = Factories.persistence.createCourseGateway();
        InscriptionGateway inscriptions = Factories.persistence.createInscriptionGateway();
        CourseWaitingListGateway waitingList = Factories.persistence.createCourseWaitingListGateway();
        for (CourseSummaryDto summary : courses.findAll(conn)) {
            if (summary.id() == courseId) continue;
            boolean enrolled = inscriptions.findByCourse(summary.id(), conn).stream()
                    .anyMatch(entry -> entry.memberId() == memberId);
            boolean waiting = waitingList.findWaitingList(summary.id(), conn).stream()
                    .anyMatch(entry -> entry.memberId() == memberId);
            if (!enrolled && !waiting) continue;
            CourseDto other = courses.findById(summary.id(), conn).orElseThrow();
            if (overlaps(course, other, conn)) {
                throw new BusinessException("El horario coincide con el cursillo " + other.name()
                        + ", en el que ya estás inscrito o en lista de espera.");
            }
        }
    }

    private boolean overlaps(CourseDto course, CourseDto other, Connection conn) {
        if (!course.startTime().isBefore(other.endTime()) || !other.startTime().isBefore(course.endTime())) {
            return false;
        }
        LocalDate start = course.startDate().isAfter(other.startDate()) ? course.startDate() : other.startDate();
        LocalDate end = course.endDate().isBefore(other.endDate()) ? course.endDate() : other.endDate();
        CourseGateway gateway = Factories.persistence.createCourseGateway();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            if (runsOn(course, date.getDayOfWeek()) && runsOn(other, date.getDayOfWeek())
                    && !gateway.isSessionCancelled(course.id(), date, conn)
                    && !gateway.isSessionCancelled(other.id(), date, conn)) return true;
        }
        return false;
    }

    private boolean runsOn(CourseDto course, DayOfWeek day) {
        return switch (day) {
            case MONDAY -> course.monday();
            case TUESDAY -> course.tuesday();
            case WEDNESDAY -> course.wednesday();
            case THURSDAY -> course.thursday();
            case FRIDAY -> course.friday();
            case SATURDAY -> course.saturday();
            case SUNDAY -> false;
        };
    }
}
