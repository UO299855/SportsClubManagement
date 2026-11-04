package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;

public class AddMemberToCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;

    public AddMemberToCourse(int courseId, int memberId) {
        this.courseId = courseId;
        this.memberId = memberId;
    }

    @Override
    public Void execute(Connection conn) {
        var course = CourseInscriptionPeriod.lockCourse(courseId, conn);
        if (Factories.persistence.createMemberGateway().findById(memberId, conn).isEmpty()) {
            throw new BusinessException("El socio seleccionado no existe.");
        }
        var gateway = Factories.persistence.createInscriptionGateway();
        boolean enrolled = gateway.findByCourse(courseId, conn).stream()
                .anyMatch(inscription -> inscription.memberId() == memberId);
        boolean waiting = gateway.findWaitingList(courseId, conn).stream()
                .anyMatch(member -> member.memberId() == memberId);
        if (enrolled || waiting) {
            throw new BusinessException("El socio ya está inscrito o en la lista de espera del cursillo.");
        }
        RemoveMemberFromCourse.fillAvailablePlaces(courseId, course, conn);
        if (CourseInscriptionPeriod.availablePlaces(courseId, course, conn) > 0) {
            CourseInscriptionPeriod.enroll(courseId, memberId, conn);
        } else {
            gateway.insertWaitingMember(courseId, memberId, conn);
        }
        return null;
    }
}
