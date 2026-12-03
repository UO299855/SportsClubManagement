package ips.clubmanagement.model.service.course.commands;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.CourseService.MemberCourseHistory;

public class FindMemberCourseHistory implements Command<List<MemberCourseHistory>> {

    private final int memberId;

    public FindMemberCourseHistory(int memberId) {
        this.memberId = memberId;
    }

    @Override
    public List<MemberCourseHistory> execute(Connection conn) {
        List<InscriptionDto> inscriptions = Factories.persistence.createInscriptionGateway()
                .findAllIncludingInactive(conn).stream()
                .filter(inscription -> inscription.memberId() == memberId)
                .toList();
        List<MemberCourseHistory> history = new ArrayList<>();
        for (Course course : new FindCourses().execute(conn)) {
            List<InscriptionDto> courseInscriptions = inscriptions.stream()
                    .filter(inscription -> inscription.courseId().equals(course.getId())).toList();
            Integer waitingPosition = null;
            if (!course.getEndDate().isBefore(LocalDate.now())) {
                var waiting = Factories.persistence.createCourseWaitingListGateway()
                        .findWaitingList(course.getId(), conn);
                for (int i = 0; i < waiting.size(); i++) {
                    if (waiting.get(i).memberId() == memberId) {
                        waitingPosition = i + 1;
                        break;
                    }
                }
            }
            if (!courseInscriptions.isEmpty() || waitingPosition != null) {
                boolean active = courseInscriptions.stream().anyMatch(InscriptionDto::active);
                history.add(new MemberCourseHistory(course, active, waitingPosition));
            }
        }
        return history;
    }
}
