package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway.WaitingMemberDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public class RemoveMemberFromCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;

    public RemoveMemberFromCourse(int courseId, int memberId) {
        this.courseId = courseId;
        this.memberId = memberId;
    }

    @Override
    public Void execute(Connection conn) {
        CourseDto course = CourseInscriptionPeriod.lockCourse(courseId, conn);
        InscriptionGateway gateway = Factories.persistence.createInscriptionGateway();
        CourseWaitingListGateway waitingList = Factories.persistence.createCourseWaitingListGateway();
        List<InscriptionDto> inscriptions = gateway.findByCourse(courseId, conn).stream()
                .filter(entry -> entry.memberId() == memberId).toList();
        Optional<WaitingMemberDto> waiting = waitingList.findWaitingList(courseId, conn).stream()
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
        CourseWaitingListGateway gateway = Factories.persistence.createCourseWaitingListGateway();
        int available = CourseInscriptionPeriod.availablePlaces(courseId, course, conn);
        for (WaitingMemberDto waiting : gateway.findWaitingList(courseId, conn)) {
            if (available <= 0) break;
            CourseInscriptionPeriod.enroll(courseId, waiting.memberId(), conn);
            if (!gateway.markAssigned(waiting.id(), conn)) {
                throw new BusinessException("No se ha podido actualizar la lista de espera.");
            }
            available--;
        }
    }
}
