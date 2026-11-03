package ips.clubmanagement.model.service.member.command;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.entity.creation.MemberCreator;
import ips.clubmanagement.model.service.command.Command;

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
