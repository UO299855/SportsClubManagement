package ips.clubmanagement.model.service.course;

import ips.clubmanagement.model.entity.Course;

public interface CourseService {
    int getAvailablePlaces(Course course);
    int validateCapacity(Course course);
    void createCourse(Course course);
}
