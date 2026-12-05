package clubmanagement.model.service.member.auditing.impl;

import clubmanagement.model.entity.member.auditing.BaseDataRequest;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.member.auditing.MemberDataAuditingService;
import clubmanagement.model.service.member.auditing.impl.commands.FindDuring;

import java.time.LocalDate;
import java.util.List;

public class MemberDataAuditingServiceImpl implements MemberDataAuditingService {
    @Override
    public List<BaseDataRequest> findDuring(LocalDate start, LocalDate end) {
        return CommandExecutor.execute(new FindDuring(start, end));
    }
}
