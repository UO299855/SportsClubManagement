package ips.clubmanagement.model.service.course.commands;

import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.creation.MemberCreator;
import ips.clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindEnrolledMembers implements Command<List<Member>> {

    private final int courseId;

    public FindEnrolledMembers(int courseId) {
        this.courseId = courseId;
    }

    @Override
    public List<Member> execute(Connection conn) {
        List<Integer> memberIds = Factories.persistence.createInscriptionGateway().findByCourse(courseId, conn).stream()
                .map(inscription -> inscription.memberId()).distinct().toList();
        return Factories.persistence.createMemberGateway().findAll(conn).stream()
                .filter(member -> memberIds.contains(member.id()))
                .map(MemberCreator::fromDto).toList();
    }
}
