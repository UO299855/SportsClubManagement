package clubmanagement.model.service.voucher.commands;

import java.sql.Connection;
import java.util.List;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.member.MemberGateway;
import clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

public class FindAllMembers implements Command<List<MemberDto>> {

    private final MemberGateway members =
            Factories.persistence.createMemberGateway();

    @Override
    public List<MemberDto> execute(Connection conn)
            throws PersistenceException {

        return members.findAll(conn);
    }
}
