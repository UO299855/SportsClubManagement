package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.course.CourseService.WaitingList;
import ips.clubmanagement.model.service.course.CourseService.WaitingMember;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class GetCourseWaitingList implements Command<WaitingList> {

    private final int courseId;
    private final LocalDate month;

    public GetCourseWaitingList(int courseId, LocalDate month) {
        this.courseId = courseId;
        this.month = CourseInscriptionPeriod.normalize(month);
    }

    @Override
    public WaitingList execute(Connection conn) {
        // La misma exclusión que en altas y bajas permite leer plazas y cola coherentes.
        if (!Factories.persistence.createCourseGateway().lockCourse(courseId, conn)) {
            throw new BusinessException("El cursillo seleccionado no existe.");
        }
        var course = CourseInscriptionPeriod.findCourse(courseId, month, conn);
        var gateway = Factories.persistence.createInscriptionGateway();
        List<WaitingMember> members = new ArrayList<>();
        for (var waiting : gateway.findWaitingList(courseId, month, conn)) {
            members.add(new WaitingMember(members.size() + 1, waiting.memberId(),
                    waiting.memberName(), waiting.requestedAt()));
        }
        int available = course.maxPlaces() - gateway.findByCourseAndMonth(courseId, month, conn).size();
        return new WaitingList(Math.max(0, available), List.copyOf(members));
    }
}
