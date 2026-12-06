package clubmanagement.model.service.auth;

import clubmanagement.model.entity.Employee;
import clubmanagement.model.entity.Member;

/**
 * Result of a successful sign-in. Exactly one of the two profiles is present.
 */
public record AuthenticatedUser(String username, Employee employee, Member member) {

    public boolean isEmployee() {
        return employee != null;
    }

    public boolean isMember() {
        return member != null;
    }
}
