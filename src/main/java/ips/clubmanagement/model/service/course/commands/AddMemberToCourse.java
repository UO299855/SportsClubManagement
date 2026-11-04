package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.time.LocalDate;

public class AddMemberToCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;
    private final LocalDate month;

    public AddMemberToCourse(int courseId, int memberId, LocalDate month) {
        this.courseId = courseId;
        this.memberId = memberId;
        this.month = CourseInscriptionPeriod.normalize(month);
    }

    @Override
    public Void execute(Connection conn) {
        var course = CourseInscriptionPeriod.lockCourse(courseId, month, conn);
        if (Factories.persistence.createMemberGateway().findById(memberId, conn).isEmpty()) {
            throw new BusinessException("El socio seleccionado no existe.");
        }
        var gateway = Factories.persistence.createInscriptionGateway();
        boolean enrolled = gateway.findByCourseAndMonth(courseId, month, conn).stream()
                .anyMatch(inscription -> inscription.memberId() == memberId);
        boolean waiting = gateway.findWaitingList(courseId, month, conn).stream()
                .anyMatch(member -> member.memberId() == memberId);
        if (enrolled || waiting) {
            throw new BusinessException("El socio ya está inscrito o en la lista de espera de ese mes.");
        }
        RemoveMemberFromCourse.fillAvailablePlaces(courseId, month, course.maxPlaces(), conn);
        if (gateway.findByCourseAndMonth(courseId, month, conn).size() < course.maxPlaces()) {
            gateway.insert(new InscriptionDto(null, memberId, courseId, LocalDate.now(), month), conn);
        } else {
            gateway.insertWaitingMember(courseId, memberId, month, conn);
        }
        return null;
    }
}
