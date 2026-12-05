package clubmanagement.model.service.member;

import clubmanagement.model.entity.Member;

import java.util.List;

public interface MemberService {
    List<Member> findAll();
    void addMember(Member member);
}
