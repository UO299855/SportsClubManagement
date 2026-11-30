package ips.clubmanagement.model.service.member.auditing.impl;

import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import ips.clubmanagement.model.service.member.auditing.impl.commands.FindDuring;

import java.time.LocalDate;
import java.util.List;

public class MemberDataAuditingServiceImpl implements MemberDataAuditingService {
    @Override
    public List<BaseDataRequest> findDuring(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindDuring(start, end));
    }
}
