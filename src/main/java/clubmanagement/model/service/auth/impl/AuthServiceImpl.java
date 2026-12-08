package clubmanagement.model.service.auth.impl;

import clubmanagement.model.service.auth.AuthService;
import clubmanagement.model.service.auth.AuthenticatedUser;
import clubmanagement.model.service.auth.commands.Authenticate;
import clubmanagement.model.service.auth.commands.FindUsernameForEmployee;
import clubmanagement.model.service.command.CommandExecutor;

import java.util.Optional;

public class AuthServiceImpl implements AuthService {

    @Override
    public AuthenticatedUser authenticate(String username, String password) {
        return CommandExecutor.execute(new Authenticate(username, password));
    }

    @Override
    public Optional<String> findUsernameForEmployee(int employeeId) {
        return CommandExecutor.execute(new FindUsernameForEmployee(employeeId));
    }
}
