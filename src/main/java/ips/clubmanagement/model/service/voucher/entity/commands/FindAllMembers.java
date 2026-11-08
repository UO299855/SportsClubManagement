package ips.clubmanagement.model.service.voucher.entity.commands;

import java.sql.Connection;
import java.util.List;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.db.tdg.member.MemberGateway;
import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;

public class FindAllMembers implements Command<List<MemberDto>> {

    private final MemberGateway members =
            Factories.persistence.createMemberGateway();

    @Override
    public List<MemberDto> execute(Connection conn)
            throws PersistenceException {

        return members.findAll(conn);
    }
}
