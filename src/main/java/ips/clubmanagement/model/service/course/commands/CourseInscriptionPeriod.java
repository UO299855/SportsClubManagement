package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.db.tdg.course.CourseGateway.CourseDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import java.sql.Connection;
import java.time.LocalDate;

class CourseInscriptionPeriod {

    static LocalDate normalize(LocalDate month) {
        if (month == null) {
            throw new BusinessException("Selecciona el mes de inscripción.");
        }
        return month.withDayOfMonth(1);
    }

    static CourseDto findCourse(int courseId, LocalDate month, Connection conn) {
        CourseDto course = Factories.persistence.createCourseGateway().findById(courseId, conn)
                .orElseThrow(() -> new BusinessException("El cursillo seleccionado no existe."));
        if (month.isBefore(course.startDate().withDayOfMonth(1))
                || month.isAfter(course.endDate().withDayOfMonth(1))) {
            throw new BusinessException("El mes seleccionado está fuera de las fechas del cursillo.");
        }
        return course;
    }

    static CourseDto lockCourse(int courseId, LocalDate month, Connection conn) {
        if (!Factories.persistence.createCourseGateway().lockCourse(courseId, conn)) {
            throw new BusinessException("El cursillo seleccionado no existe.");
        }
        CourseDto course = findCourse(courseId, month, conn);
        if (month.isBefore(LocalDate.now().withDayOfMonth(1)) || course.endDate().isBefore(LocalDate.now())) {
            throw new BusinessException("No se pueden cambiar inscripciones de meses o cursillos finalizados.");
        }
        return course;
    }
}
