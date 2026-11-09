package ips.clubmanagement.db.tdg.course_waiting_list.impl;

import ips.clubmanagement.db.AppDatabase;
import ips.clubmanagement.db.tdg.course_waiting_list.CourseWaitingListGateway;
import ips.clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.List;
import java.util.Properties;

public class CourseWaitingListGatewayImpl implements CourseWaitingListGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/course_waiting_list.properties");

    @Override
    public List<WaitingMemberDto> findWaitingList(int courseId, Connection conn) {
        return AppDatabase.executeQueryPojo(WaitingMemberDto.class,
                QUERIES.getProperty("courseWaitingList.findWaitingList"), conn, courseId);
    }

    @Override
    public int insertWaitingMember(int courseId, int memberId, Connection conn) {
        return AppDatabase.executeInsert(QUERIES.getProperty("courseWaitingList.insertWaitingMember"),
                conn, courseId, memberId);
    }

    @Override
    public boolean deleteWaitingMember(int id, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("courseWaitingList.deleteWaitingMember"), conn, id) > 0;
    }

    @Override
    public boolean markAssigned(int id, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("courseWaitingList.markAssigned"), conn, id) > 0;
    }

    @Override
    public List<PendingAssignmentDto> findPendingAssignments(int memberId, Connection conn) {
        return AppDatabase.executeQueryPojo(PendingAssignmentDto.class,
                QUERIES.getProperty("courseWaitingList.findPendingAssignments"), conn, memberId);
    }

    @Override
    public boolean deletePendingAssignment(int id, int memberId, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("courseWaitingList.deletePendingAssignment"),
                conn, id, memberId) > 0;
    }

    @Override
    public boolean deletePendingAssignmentForCourse(int courseId, int memberId, Connection conn) {
        return AppDatabase.executeUpdate(QUERIES.getProperty("courseWaitingList.deletePendingAssignmentForCourse"),
                conn, courseId, memberId) > 0;
    }
}
