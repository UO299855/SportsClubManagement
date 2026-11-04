package ips.clubmanagement.model.service.course;

import ips.clubmanagement.model.entity.Course;
import java.time.LocalDateTime;
import java.util.List;

public interface CourseService {
    record WaitingMember(int position, int memberId, String memberName, LocalDateTime requestedAt) {}
    record WaitingList(int availablePlaces, List<WaitingMember> members) {}

    int getAvailablePlaces(Course course);
    int validateCapacity(Course course);
    void createCourse(Course course);
    void addMemberToCourse(int courseId, int memberId);
    void removeMemberFromCourse(int courseId, int memberId);
    WaitingList getWaitingList(int courseId);
    List<Course> findAllCourses();
}
