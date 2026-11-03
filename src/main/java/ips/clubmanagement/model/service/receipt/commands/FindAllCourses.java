package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptService.CourseOption;

import java.sql.Connection;
import java.util.List;

public class FindAllCourses implements Command<List<CourseOption>> {

    @Override
    public List<CourseOption> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createCourseGateway()
                .findAll(conn)
                .stream()
                .map(course -> new CourseOption(course.id(), course.name()))
                .toList();
    }
}
