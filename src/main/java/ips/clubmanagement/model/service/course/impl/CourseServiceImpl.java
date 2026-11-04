package ips.clubmanagement.model.service.course.impl;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.InsufficientCourseCapacityException;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
import ips.clubmanagement.model.service.course.commands.GetAvailablePlaces;
import ips.clubmanagement.model.service.course.commands.AddMemberToCourse;
import ips.clubmanagement.model.service.course.commands.RemoveMemberFromCourse;
import ips.clubmanagement.model.service.course.commands.GetCourseWaitingList;
import ips.clubmanagement.model.service.course.commands.FindCourses;
import java.time.LocalDate;
import java.util.List;

public class CourseServiceImpl implements CourseService {

    @Override
    public int getAvailablePlaces(Course course) {
        return CommandExecutor.execute(new GetAvailablePlaces(course));
    }

    @Override
    public int validateCapacity(Course course) {
        int available = getAvailablePlaces(course);
        if (course.getMaxPlaces() <= 0) {
            throw new BusinessException("El número de plazas debe ser positivo.");
        }
        if (course.getMaxPlaces() > available) {
            throw new InsufficientCourseCapacityException(course.getMaxPlaces(), available);
        }
        return available;
    }

    @Override
    public void createCourse(Course course) {
        CommandExecutor.execute(new CreateCourse(course));
    }

    @Override
    public void addMemberToCourse(int courseId, int memberId, LocalDate month) {
        CommandExecutor.execute(new AddMemberToCourse(courseId, memberId, month));
    }

    @Override
    public void removeMemberFromCourse(int courseId, int memberId, LocalDate month) {
        CommandExecutor.execute(new RemoveMemberFromCourse(courseId, memberId, month));
    }

    @Override
    public WaitingList getWaitingList(int courseId, LocalDate month) {
        return CommandExecutor.execute(new GetCourseWaitingList(courseId, month));
    }

    @Override
    public List<Course> findAllCourses() {
        return CommandExecutor.execute(new FindCourses());
    }
}
