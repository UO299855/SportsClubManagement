package ips.clubmanagement.model.service.member.impl;

import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.command.FindAllMembers;

import java.util.List;

public class MemberServiceImpl implements MemberService {

    @Override
    public List<Member> findAll() {
        return CommandExecutor.execute(new FindAllMembers());
    }
}
