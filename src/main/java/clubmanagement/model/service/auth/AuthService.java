package clubmanagement.model.service.auth;

import java.util.Optional;

public interface AuthService {

    /**
     * Authenticates an employee, member or auditor account.
     *
     * @throws clubmanagement.model.BusinessException when the credentials are
     *         incorrect, the employee account is inactive or the member account
     *         has been anonymised.
     */
    AuthenticatedUser authenticate(String username, String password);

    Optional<String> findUsernameForEmployee(int employeeId);
}
