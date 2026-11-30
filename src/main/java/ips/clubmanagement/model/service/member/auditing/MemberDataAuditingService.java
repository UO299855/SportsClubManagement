package ips.clubmanagement.model.service.member.auditing;

import ips.clubmanagement.model.entity.member.auditing.BaseDataRequest;

import java.time.LocalDate;
import java.util.List;

public interface MemberDataAuditingService {
    List<BaseDataRequest> findDuring(LocalDate start, LocalDate end);
}
