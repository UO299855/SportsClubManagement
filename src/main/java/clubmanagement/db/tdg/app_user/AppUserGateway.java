package clubmanagement.db.tdg.app_user;

import clubmanagement.db.exception.PersistenceException;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.Optional;

public interface AppUserGateway {

    record AppUserDto(
            Integer id,
            String username,
            String passwordHash,
            Integer employeeId,
            Integer memberId
    ) {
    }

    /**
     * Flat projection used by the sign-in query. It includes the profile data
     * needed to build the current user, even when the profile is inactive.
     */
    record AuthUserDto(
            Integer id,
            String username,
            String passwordHash,
            Integer employeeId,
            String employeeName,
            String employeeRole,
            Boolean employeeActive,
            Integer employeeVacationDays,
            Integer employeePersonalLeaveDays,
            Integer employeeTeamId,
            String employeeTeamName,
            Integer memberId,
            String memberName,
            LocalDate memberBirthDate,
            Boolean memberLargeFamily,
            String memberIban,
            String memberNif,
            Boolean memberActive,
            Integer auditorId,
            String auditorName
    ) {
    }

    Optional<AppUserDto> findByUsername(String username, Connection conn) throws PersistenceException;

    Optional<AppUserDto> findByEmployeeId(int employeeId, Connection conn) throws PersistenceException;

    Optional<AuthUserDto> findAuthenticationByUsername(String username, Connection conn)
            throws PersistenceException;

    int insert(AppUserDto user, Connection conn) throws PersistenceException;

    boolean update(AppUserDto user, Connection conn) throws PersistenceException;
}
