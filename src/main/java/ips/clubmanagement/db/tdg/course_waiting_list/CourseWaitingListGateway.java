package ips.clubmanagement.db.tdg.course_waiting_list;

import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.List;

public interface CourseWaitingListGateway {

    record WaitingMemberDto(Integer id, Integer memberId, String memberName,
                            LocalDateTime requestedAt) {}
    record PendingAssignmentDto(Integer id, String courseName) {}

    List<WaitingMemberDto> findWaitingList(int courseId, Connection conn);
    int insertWaitingMember(int courseId, int memberId, Connection conn);
    boolean deleteWaitingMember(int id, Connection conn);
    boolean markAssigned(int id, Connection conn);
    List<PendingAssignmentDto> findPendingAssignments(int memberId, Connection conn);
    boolean deletePendingAssignment(int id, int memberId, Connection conn);
    boolean deletePendingAssignmentForCourse(int courseId, int memberId, Connection conn);
}
