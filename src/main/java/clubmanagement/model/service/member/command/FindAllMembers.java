package clubmanagement.model.service.member.command;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.member.MemberGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Member;
import clubmanagement.model.entity.creation.MemberCreator;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.List;

public class FindAllMembers implements Command<List<Member>> {
    private final static MemberGateway memberGateway = Factories.persistence.createMemberGateway();

    @Override
    public List<Member> execute(Connection conn) throws PersistenceException, BusinessException {
        return memberGateway
                .findAll(conn)
                .stream()
                .map(MemberCreator::fromDto)
                .toList();
    }
}
