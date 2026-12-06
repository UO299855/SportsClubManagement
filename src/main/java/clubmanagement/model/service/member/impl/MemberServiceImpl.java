package clubmanagement.model.service.member.impl;

import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.app_user.AppUserGateway.AppUserDto;
import clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Member;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.auth.PasswordHasher;
import clubmanagement.model.service.command.CommandExecutor;
import clubmanagement.model.service.member.MemberService;
import clubmanagement.model.service.member.command.FindAllMembers;

import java.util.List;
import java.time.LocalDate;

public class MemberServiceImpl implements MemberService {

    @Override
    public void addMember(Member member) {
        addMember(member, null, null);
    }

    @Override
    public void addMember(Member member, String username, String password) {
        MemberDto dto = validateAndBuildDto(member);
        boolean credentialsProvided = username != null || password != null;
        String normalized = null;
        if (credentialsProvided) {
            Credentials.validateUsername(username);
            Credentials.validatePassword(password);
            normalized = Credentials.normalizeUsername(username);
        }
        final String finalUsername = normalized;

        int id = CommandExecutor.execute(conn -> {
            int memberId = Factories.persistence.createMemberGateway().insert(dto, conn);
            if (credentialsProvided) {
                AppUserGateway gateway = Factories.persistence.createAppUserGateway();
                if (gateway.findByUsername(finalUsername, conn).isPresent()) {
                    throw new BusinessException("Ese nombre de usuario ya está en uso.");
                }
                gateway.insert(new AppUserDto(null, finalUsername, PasswordHasher.hash(password),
                        null, memberId), conn);
            }
            return memberId;
        });
        member.setId(id);
        member.setName(dto.name());
    }

    private MemberDto validateAndBuildDto(Member member) {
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

        return new MemberDto(null, name, member.getBirthDate(), member.isLargeFamily(),
                iban == null || iban.isEmpty() ? null : iban,
                nif);
    }

    public List<Member> findAll() {
        return CommandExecutor.execute(new FindAllMembers());
    }
}
