package ips.clubmanagement.model.entity.creation;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.model.entity.Member;

import java.time.LocalDate;

public class MemberCreator {

    private LocalDate birthDate;
    private Integer id;
    private String name;
    private boolean largeFamily;
    private String iban;
    private String nif;
    private boolean active = true;

    public static Member fromDto(MemberDto dto) {
        return new MemberCreator()
                .withId(dto.id())
                .withName(dto.name())
                .withBirthDate(dto.birthDate())
                .withLargeFamily(dto.largeFamily())
                .withIban(dto.iban())
                .withNif(dto.nif())
                .withActive(dto.isActive())
                .build();
    }

    public MemberCreator withName(String name) {
        this.name = name;
        return this;
    }

    public MemberCreator withId(Integer id) {
        this.id = id;
        return this;
    }

    private MemberCreator withBirthDate(LocalDate date) {
        this.birthDate = date;
        return this;
    }

    private MemberCreator withLargeFamily(boolean largeFamily) {
        this.largeFamily = largeFamily;
        return this;
    }

    public MemberCreator withIban(String iban) {
        this.iban = iban;
        return this;
    }

    public MemberCreator withNif(String nif) {
        this.nif = nif;
        return this;
    }

    public MemberCreator withActive(boolean active) {
        this.active = active;
        return this;
    }

    public Member build() {
        Member member = new Member();
        member.setId(this.id);
        member.setBirthDate(this.birthDate);
        member.setLargeFamily(this.largeFamily);
        member.setName(this.name);
        member.setIban(this.iban);
        member.setNif(this.nif);
        member.setActive(this.active);
        return member;
    }
}
