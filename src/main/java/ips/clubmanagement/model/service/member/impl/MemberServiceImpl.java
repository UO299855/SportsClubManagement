package ips.clubmanagement.model.service.member.impl;

import ips.clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import ips.clubmanagement.factory.Factories;
import ips.clubmanagement.model.BusinessException;
import ips.clubmanagement.model.entity.Member;
import ips.clubmanagement.model.service.command.CommandExecutor;
import ips.clubmanagement.model.service.member.MemberService;
import ips.clubmanagement.model.service.member.command.FindAllMembers;

import java.util.List;
import java.time.LocalDate;

public class MemberServiceImpl implements MemberService {

    @Override
    public void addMember(Member member) {
        if (member == null || member.getName() == null || member.getName().isBlank()) {
            throw new BusinessException("El nombre del socio es obligatorio.");
        }
        if (!member.isDataTermsAccepted()) {
            throw new BusinessException("El socio debe aceptar los términos de uso de sus datos.");
        }
        String name = member.getName().trim();
        if (name.length() > 100) {
            throw new BusinessException("El nombre del socio no puede superar los 100 caracteres.");
        }
        if (member.getBirthDate() != null && member.getBirthDate().isAfter(LocalDate.now())) {
            throw new BusinessException("La fecha de nacimiento no puede ser futura.");
        }
        String iban = member.getIban() == null ? null : member.getIban().trim();
        String nif = member.getNif() == null ? null : member.getNif().trim();
        if (nif == null || nif.isEmpty()) {
            throw new BusinessException("El NIF del socio es obligatorio.");
        }
        if (iban != null && iban.length() > 34) {
            throw new BusinessException("El IBAN no puede superar los 34 caracteres.");
        }
        if (nif.length() > 20) {
            throw new BusinessException("El NIF no puede superar los 20 caracteres.");
        }

        MemberDto dto = new MemberDto(null, name, member.getBirthDate(), member.isLargeFamily(),
                iban == null || iban.isEmpty() ? null : iban,
                nif);
        int id = CommandExecutor.execute(conn ->
                Factories.persistence.createMemberGateway().insert(dto, conn));
        member.setId(id);
        member.setName(name);
    }

    public List<Member> findAll() {
        return CommandExecutor.execute(new FindAllMembers());
    }
}
