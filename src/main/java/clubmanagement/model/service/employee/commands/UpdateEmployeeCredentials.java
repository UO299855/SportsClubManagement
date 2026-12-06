package clubmanagement.model.service.employee.commands;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.tdg.app_user.AppUserGateway.AppUserDto;
import clubmanagement.factory.Factories;
import clubmanagement.model.BusinessException;
import clubmanagement.model.service.auth.Credentials;
import clubmanagement.model.service.auth.PasswordHasher;
import clubmanagement.model.service.command.Command;

import java.sql.Connection;
import java.util.Optional;

/**
 * Creates or updates the credentials of an employee. A blank password keeps
 * the current hash, which allows the administrator to change only the
 * username.
 */
public class UpdateEmployeeCredentials implements Command<Void> {

    private final int employeeId;
    private final String username;
    private final String newPassword;

    public UpdateEmployeeCredentials(int employeeId, String username, String newPassword) {
        this.employeeId = employeeId;
        this.username = username;
        this.newPassword = newPassword;
    }

    @Override
    public Void execute(Connection conn) throws PersistenceException {
        if (employeeId <= 0) {
            throw new BusinessException("Debes proporcionar un empleado con un identificador válido.");
        }
        boolean passwordProvided = newPassword != null && !newPassword.isEmpty();
        String normalized = username == null || username.isBlank()
                ? null
                : Credentials.normalizeUsername(username);

        if (normalized != null) {
            Credentials.validateUsername(normalized);
        }
        if (passwordProvided) {
            Credentials.validatePassword(newPassword);
        }
        if (normalized == null && !passwordProvided) {
            return null;
        }

        AppUserGateway gateway = Factories.persistence.createAppUserGateway();
        Optional<AppUserDto> current = gateway.findByEmployeeId(employeeId, conn);

        if (current.isEmpty()) {
            if (normalized == null) {
                throw new BusinessException("El nombre de usuario es obligatorio.");
            }
            if (!passwordProvided) {
                throw new BusinessException("La contraseña es obligatoria para crear las credenciales.");
            }
            ensureUsernameAvailable(gateway, normalized, null, conn);
            gateway.insert(new AppUserDto(null, normalized, PasswordHasher.hash(newPassword),
                    employeeId, null), conn);
            return null;
        }

        AppUserDto account = current.get();
        if (normalized != null) {
            ensureUsernameAvailable(gateway, normalized, account.id(), conn);
        }
        String finalUsername = normalized != null ? normalized : account.username();
        String finalHash = passwordProvided
                ? PasswordHasher.hash(newPassword)
                : account.passwordHash();
        boolean updated = gateway.update(new AppUserDto(account.id(), finalUsername,
                finalHash, account.employeeId(), account.memberId()), conn);
        if (!updated) {
            throw new BusinessException("No se han podido actualizar las credenciales.");
        }
        return null;
    }

    private void ensureUsernameAvailable(AppUserGateway gateway, String username,
                                         Integer currentId, Connection conn) {
        gateway.findByUsername(username, conn).ifPresent(other -> {
            if (currentId == null || !currentId.equals(other.id())) {
                throw new BusinessException("Ese nombre de usuario ya está en uso.");
            }
        });
    }
}
