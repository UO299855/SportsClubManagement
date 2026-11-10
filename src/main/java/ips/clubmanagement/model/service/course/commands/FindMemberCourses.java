package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway.WaitingMemberDto;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.CourseService.MemberCourse;
import ips.clubmanagement.model.entity.MemberCourseStatus;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class FindMemberCourses implements Command<List<MemberCourse>> {

    private final int memberId;
    private final String sport;

    public FindMemberCourses(int memberId) {
        this(memberId, null);
    }

    public FindMemberCourses(int memberId, String sport) {
        this.memberId = memberId;
        this.sport = sport == null ? "" : sport.trim();
    }

    @Override
    public List<MemberCourse> execute(Connection conn) {
        InscriptionGateway gateway = Factories.persistence.createInscriptionGateway();
        CourseWaitingListGateway waitingList = Factories.persistence.createCourseWaitingListGateway();
        List<MemberCourse> result = new ArrayList<>();
        for (Course course : new FindCourses().execute(conn)) {
            if (course.getEndDate().isBefore(LocalDate.now())) continue;
            if (!sport.isEmpty() && !course.getSport().equalsIgnoreCase(sport)) continue;

            List<InscriptionDto> inscriptions = gateway.findByCourse(course.getId(), conn);
            long occupied = inscriptions.stream().map(entry -> entry.memberId()).distinct().count();
            int available = (int) Math.max(0, course.getMaxPlaces() - occupied);
            boolean enrolled = inscriptions.stream().anyMatch(entry -> entry.memberId() == memberId);
            List<WaitingMemberDto> waiting = waitingList.findWaitingList(course.getId(), conn);
            Integer position = null;
            for (int i = 0; i < waiting.size(); i++) {
                if (waiting.get(i).memberId() == memberId) {
                    position = i + 1;
                    break;
                }
            }
            MemberCourseStatus status = enrolled ? MemberCourseStatus.ENROLLED
                    : position != null ? MemberCourseStatus.WAITING : MemberCourseStatus.NOT_ENROLLED;
            result.add(new MemberCourse(course, available, status, enrolled ? null : position));
        }
        return result;
    }
}
