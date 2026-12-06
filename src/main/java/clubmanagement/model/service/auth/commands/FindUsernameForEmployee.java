package clubmanagement.model.service.auth.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.factory.Factories;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.Optional;

public class FindUsernameForEmployee implements Command<Optional<String>> {

    private final int employeeId;

    public FindUsernameForEmployee(int employeeId) {
        this.employeeId = employeeId;
    }

    @Override
    public Optional<String> execute(Connection conn) throws PersistenceException {
        return Factories.persistence.createAppUserGateway()
                .findByEmployeeId(employeeId, conn)
                .map(AppUserGateway.AppUserDto::username);
    }
}
