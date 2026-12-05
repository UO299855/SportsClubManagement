package clubmanagement.model.service.course.impl.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.course.CourseGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Course;
import clubmanagement.model.entity.creation.CourseCreator;
import clubmanagement.model.service.command.Command;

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
