package clubmanagement.model.service.auth;

import clubmanagement.model.entity.Auditor;
import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Member;

/**
 * Result of a successful sign-in. Exactly one of the three profiles is present.
 */
public record AuthenticatedUser(String username, Employee employee, Member member, Auditor auditor) {

    public AuthenticatedUser(String username, Employee employee, Member member) {
        this(username, employee, member, null);
    }

    public boolean isEmployee() {
        return employee != null;
    }

    public boolean isMember() {
        return member != null;
    }

    public boolean isAuditor() {
        return auditor != null;
    }
}
