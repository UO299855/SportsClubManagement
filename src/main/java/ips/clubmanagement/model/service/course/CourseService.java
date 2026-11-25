package ips.clubmanagement.model.service.course;

import ips.clubmanagement.model.entity.Course;
import ips.clubmanagement.model.entity.MemberCourseStatus;
import ips.clubmanagement.model.entity.Member;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface CourseService {
    record WaitingMember(int position, int memberId, String memberName, LocalDateTime requestedAt) {}
    record WaitingList(int availablePlaces, List<WaitingMember> members) {}
    record MemberCourse(Course course, int availablePlaces, MemberCourseStatus status, Integer waitingPosition) {}
    record MemberCourseHistory(Course course, boolean active, Integer waitingPosition) {}
    record PendingAssignment(int id, String courseName) {}

    int getAvailablePlaces(Course course);
    int validateCapacity(Course course);
    void createCourse(Course course);
    void addMemberToCourse(int courseId, int memberId);
    void removeMemberFromCourse(int courseId, int memberId);
    WaitingList getWaitingList(int courseId);
    List<Member> findEnrolledMembers(int courseId);
    List<Course> findAllCourses();
    List<MemberCourse> findCoursesForMember(int memberId);
    List<MemberCourse> findCoursesForMember(int memberId, String sport);
    List<MemberCourseHistory> findMemberCourseHistory(int memberId);
    List<PendingAssignment> findPendingAssignments(int memberId);
    void acknowledgeAssignment(int memberId, int assignmentId);
    List<Course> findInTimeInterval(LocalDate start, LocalDate end);
}
