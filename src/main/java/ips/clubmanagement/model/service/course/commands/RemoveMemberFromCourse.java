package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;

public class RemoveMemberFromCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;

    public RemoveMemberFromCourse(int courseId, int memberId) {
        this.courseId = courseId;
        this.memberId = memberId;
    }

    @Override
    public Void execute(Connection conn) {
        var course = CourseInscriptionPeriod.lockCourse(courseId, conn);
        var gateway = Factories.persistence.createInscriptionGateway();
        var waitingList = Factories.persistence.createCourseWaitingListGateway();
        var inscriptions = gateway.findByCourse(courseId, conn).stream()
                .filter(entry -> entry.memberId() == memberId).toList();
        var waiting = waitingList.findWaitingList(courseId, conn).stream()
                .filter(entry -> entry.memberId() == memberId).findFirst();
        if (inscriptions.isEmpty() && waiting.isEmpty()) {
            throw new BusinessException("El socio no está inscrito ni en espera en el cursillo.");
        }
        inscriptions.forEach(entry -> gateway.deactivate(entry.id(), conn));
        waiting.ifPresent(entry -> waitingList.deleteWaitingMember(entry.id(), conn));
        waitingList.deletePendingAssignmentForCourse(courseId, memberId, conn);
        fillAvailablePlaces(courseId, course, conn);
        return null;
    }

    static void fillAvailablePlaces(int courseId, CourseDto course, Connection conn) {
        var gateway = Factories.persistence.createCourseWaitingListGateway();
        int available = CourseInscriptionPeriod.availablePlaces(courseId, course, conn);
        for (var waiting : gateway.findWaitingList(courseId, conn)) {
            if (available <= 0) break;
            CourseInscriptionPeriod.enroll(courseId, waiting.memberId(), conn);
            if (!gateway.markAssigned(waiting.id(), conn)) {
                throw new BusinessException("No se ha podido actualizar la lista de espera.");
            }
            available--;
        }
    }
}
