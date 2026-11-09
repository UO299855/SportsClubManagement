package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.CourseService.WaitingList;
import ips.clubmanagement.model.service.course.CourseService.WaitingMember;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

public class GetCourseWaitingList implements Command<WaitingList> {

    private final int courseId;

    public GetCourseWaitingList(int courseId) {
        this.courseId = courseId;
    }

    @Override
    public WaitingList execute(Connection conn) {
        var course = CourseInscriptionPeriod.findCourse(courseId, conn);
        var gateway = Factories.persistence.createCourseWaitingListGateway();
        List<WaitingMember> members = new ArrayList<>();
        for (var waiting : gateway.findWaitingList(courseId, conn)) {
            members.add(new WaitingMember(members.size() + 1, waiting.memberId(),
                    waiting.memberName(), waiting.requestedAt()));
        }
        return new WaitingList(CourseInscriptionPeriod.availablePlaces(courseId, course, conn), List.copyOf(members));
    }
}
