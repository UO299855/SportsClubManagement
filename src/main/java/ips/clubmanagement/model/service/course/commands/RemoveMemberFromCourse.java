package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.service.command.Command;
import java.sql.Connection;
import java.time.LocalDate;

public class RemoveMemberFromCourse implements Command<Void> {

    private final int courseId;
    private final int memberId;
    private final LocalDate month;

    public RemoveMemberFromCourse(int courseId, int memberId, LocalDate month) {
        this.courseId = courseId;
        this.memberId = memberId;
        this.month = CourseInscriptionPeriod.normalize(month);
    }

    @Override
    public Void execute(Connection conn) {
        var course = CourseInscriptionPeriod.lockCourse(courseId, month, conn);
        var gateway = Factories.persistence.createInscriptionGateway();
        var inscription = gateway.findByCourseAndMonth(courseId, month, conn).stream()
                .filter(entry -> entry.memberId() == memberId).findFirst();
        var waiting = gateway.findWaitingList(courseId, month, conn).stream()
                .filter(entry -> entry.memberId() == memberId).findFirst();
        if (inscription.isEmpty() && waiting.isEmpty()) {
            throw new BusinessException("El socio no está inscrito ni en espera en ese mes.");
        }
        inscription.ifPresent(entry -> gateway.delete(entry.id(), conn));
        waiting.ifPresent(entry -> gateway.deleteWaitingMember(entry.id(), conn));
        fillAvailablePlaces(courseId, month, course.maxPlaces(), conn);
        return null;
    }

    static void fillAvailablePlaces(int courseId, LocalDate month, int maxPlaces, Connection conn) {
        var gateway = Factories.persistence.createInscriptionGateway();
        int available = maxPlaces - gateway.findByCourseAndMonth(courseId, month, conn).size();
        for (var waiting : gateway.findWaitingList(courseId, month, conn)) {
            if (available <= 0) break;
            gateway.insert(new InscriptionDto(null, waiting.memberId(), courseId, LocalDate.now(), month), conn);
            gateway.deleteWaitingMember(waiting.id(), conn);
            available--;
        }
    }
}
