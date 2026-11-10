package ips.clubmanagement.model.service.course.impl.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.course.CourseGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.creation.CourseCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

public class findInTimeInterval implements Command<List<Course>> {
    private final static CourseGateway courseGateway = Factories.persistence.createCourseGateway();

    private final LocalDate start;
    private final LocalDate end;

    public findInTimeInterval(LocalDate start, LocalDate end) {
        this.start = start;
        this.end = end;
    }

    @Override
    public List<Course> execute(Connection conn) throws PersistenceException, BusinessException {
        return courseGateway
                .findInTimeInterval(this.start,this.end,conn)
                .stream()
                .map(c -> CourseCreator.fromDto(c, conn))
                .toList();
    }
}
