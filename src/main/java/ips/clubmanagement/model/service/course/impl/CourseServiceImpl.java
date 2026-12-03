package ips.clubmanagement.model.service.course.impl;

import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.course.CourseService;
import ips.clubmanagement.model.service.course.InsufficientCourseCapacityException;
import ips.clubmanagement.model.service.course.commands.CreateCourse;
import ips.clubmanagement.model.service.course.commands.GetAvailablePlaces;
import ips.clubmanagement.model.service.course.commands.AddMemberToCourse;
import ips.clubmanagement.model.service.course.commands.RemoveMemberFromCourse;
import ips.clubmanagement.model.service.course.commands.GetCourseWaitingList;
import ips.clubmanagement.model.service.course.commands.FindCourses;
import ips.clubmanagement.model.service.course.commands.FindMemberCourses;
import ips.clubmanagement.model.service.course.commands.FindMemberCourseHistory;
import ips.clubmanagement.model.service.course.commands.FindEnrolledMembers;
import ips.clubmanagement.model.service.course.impl.commands.findInTimeInterval;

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
    public void addMemberToCourse(int courseId, int memberId) {
        CommandExecutor.execute(new AddMemberToCourse(courseId, memberId));
    }

    @Override
    public void removeMemberFromCourse(int courseId, int memberId) {
        CommandExecutor.execute(new RemoveMemberFromCourse(courseId, memberId));
    }

    @Override
    public WaitingList getWaitingList(int courseId) {
        return CommandExecutor.execute(new GetCourseWaitingList(courseId));
    }

    @Override
    public List<Member> findEnrolledMembers(int courseId) {
        return CommandExecutor.execute(new FindEnrolledMembers(courseId));
    }

    @Override
    public List<Course> findAllCourses() {
        return CommandExecutor.execute(new FindCourses());
    }

    @Override
    public List<MemberCourse> findCoursesForMember(int memberId) {
        return CommandExecutor.execute(new FindMemberCourses(memberId));
    }

    @Override
    public List<MemberCourse> findCoursesForMember(int memberId, String sport) {
        return CommandExecutor.execute(new FindMemberCourses(memberId, sport));
    }

    @Override
    public List<MemberCourseHistory> findMemberCourseHistory(int memberId) {
        return CommandExecutor.execute(new FindMemberCourseHistory(memberId));
    }

    @Override
    public List<PendingAssignment> findPendingAssignments(int memberId) {
        return CommandExecutor.execute(conn -> Factories.persistence.createCourseWaitingListGateway()
                .findPendingAssignments(memberId, conn).stream()
                .map(entry -> new PendingAssignment(entry.id(), entry.courseName())).toList());
    }

    @Override
    public void acknowledgeAssignment(int memberId, int assignmentId) {
        CommandExecutor.execute(conn -> {
            Factories.persistence.createCourseWaitingListGateway()
                    .deletePendingAssignment(assignmentId, memberId, conn);
            return null;
        });
    }

    @Override
    public List<Course> findInTimeInterval(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new findInTimeInterval(start, end));
    }
}
