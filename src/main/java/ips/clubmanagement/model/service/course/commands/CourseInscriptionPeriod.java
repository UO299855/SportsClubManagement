package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;
import ips.clubmanagement.db.tdg.inscription.InscriptionGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Optional;

class CourseInscriptionPeriod {

    static CourseDto findCourse(int courseId, Connection conn) {
        if (!Factories.persistence.createCourseGateway().lockCourse(courseId, conn)) {
            throw new BusinessException("El cursillo seleccionado no existe.");
        }
        return Factories.persistence.createCourseGateway().findById(courseId, conn)
                .orElseThrow(() -> new BusinessException("El cursillo seleccionado no existe."));
    }

    static CourseDto lockCourse(int courseId, Connection conn) {
        CourseDto course = findCourse(courseId, conn);
        if (course.endDate().isBefore(LocalDate.now())) {
            throw new BusinessException("No se pueden cambiar inscripciones de cursillos finalizados.");
        }
        return course;
    }

    static int availablePlaces(int courseId, CourseDto course, Connection conn) {
        long occupied = Factories.persistence.createInscriptionGateway()
                .findByCourse(courseId, conn).stream()
                .map(InscriptionDto::memberId).distinct().count();
        return (int) Math.max(0, course.maxPlaces() - occupied);
    }

    static void enroll(int courseId, int memberId, Connection conn) {
        LocalDate acceptedDate = LocalDate.now();
        LocalDate inscriptionMonth = acceptedDate.withDayOfMonth(1);
        InscriptionGateway gateway = Factories.persistence.createInscriptionGateway();
        Optional<InscriptionDto> existing = gateway.findByMemberCourseAndMonth(
                memberId, courseId, inscriptionMonth, conn);
        if (existing.isPresent()) {
            InscriptionDto inscription = existing.get();
            gateway.update(new InscriptionDto(
                    inscription.id(),
                    memberId,
                    courseId,
                    acceptedDate,
                    inscriptionMonth,
                    true), conn);
            return;
        }
        gateway.insert(new InscriptionDto(
                null, memberId, courseId, acceptedDate, inscriptionMonth, true), conn);
    }
}
