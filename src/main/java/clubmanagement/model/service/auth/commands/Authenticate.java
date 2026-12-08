package clubmanagement.model.service.auth.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.app_user.AppUserGateway.AuthUserDto;
import clubmanagement.db.tdg.employee.EmployeeDtoBuilder;
import clubmanagement.db.tdg.employee.EmployeeGateway.EmployeeDto;
import clubmanagement.db.tdg.member.MemberGateway.MemberDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.entity.Auditor;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Member;
import clubmanagement.model.entity.creation.EmployeeCreator;
import clubmanagement.model.entity.creation.MemberCreator;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.auth.PasswordHasher;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;

public class Authenticate implements Command<AuthenticatedUser> {

    public static final String INVALID_CREDENTIALS = "Usuario o contraseña incorrectos.";
    public static final String INACTIVE_EMPLOYEE = "La cuenta está desactivada.";
    public static final String UNAVAILABLE_MEMBER = "Esta cuenta ya no está disponible.";

    private final String username;
    private final String password;

    public Authenticate(String username, String password) {
        this.username = username;
        this.password = password;
    }

    @Override
    public AuthenticatedUser execute(Connection conn) throws PersistenceException {
        String normalized = Credentials.normalizeUsername(username);
        if (normalized.isEmpty() || password == null || password.isEmpty()) {
            throw new BusinessException(INVALID_CREDENTIALS);
        }

        AppUserGateway gateway = Factories.persistence.createAppUserGateway();
        AuthUserDto user = gateway.findAuthenticationByUsername(normalized, conn)
                .orElseThrow(() -> new BusinessException(INVALID_CREDENTIALS));

        if (!PasswordHasher.verify(password, user.passwordHash())) {
            throw new BusinessException(INVALID_CREDENTIALS);
        }
        if (user.employeeId() != null) {
            if (!Boolean.TRUE.equals(user.employeeActive())) {
                throw new BusinessException(INACTIVE_EMPLOYEE);
            }
            EmployeeDto dto = new EmployeeDtoBuilder()
                    .withId(user.employeeId())
                    .withName(user.employeeName())
                    .withRole(user.employeeRole())
                    .withIsActive(user.employeeActive())
                    .withVacationDays(user.employeeVacationDays())
                    .withPersonalLeaveDays(user.employeePersonalLeaveDays())
                    .withTeamId(user.employeeTeamId())
                    .withTeamName(user.employeeTeamName())
                    .build();
            Employee employee = EmployeeCreator.createEmployee(dto);
            return new AuthenticatedUser(normalized, employee, null, null);
        }
        if (user.memberId() != null) {
            if (!Boolean.TRUE.equals(user.memberActive())) {
                throw new BusinessException(UNAVAILABLE_MEMBER);
            }
            MemberDto dto = new MemberDto(
                    user.memberId(),
                    user.memberName(),
                    user.memberBirthDate(),
                    user.memberLargeFamily(),
                    user.memberIban(),
                    user.memberNif(),
                    user.memberActive()
            );
            Member member = MemberCreator.fromDto(dto);
            return new AuthenticatedUser(normalized, null, member, null);
        }
        if (user.auditorId() != null) {
            Auditor auditor = new Auditor(user.auditorName());
            return new AuthenticatedUser(normalized, null, null, auditor);
        }
        throw new BusinessException(INVALID_CREDENTIALS);
    }
}
