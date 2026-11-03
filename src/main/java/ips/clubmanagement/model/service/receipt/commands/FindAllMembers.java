package ips.clubmanagement.model.service.receipt.commands;

import ips.clubmanagement.db.exception.PersistenceException;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.service.command.Command;
import ips.clubmanagement.model.service.receipt.ReceiptService.MemberOption;

import java.sql.Connection;
import java.util.List;

public class FindAllMembers implements Command<List<MemberOption>> {

    @Override
    public List<MemberOption> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createMemberGateway()
                .findAll(conn)
                .stream()
                .map(member -> new MemberOption(member.id(), member.name()))
                .toList();
    }
}
