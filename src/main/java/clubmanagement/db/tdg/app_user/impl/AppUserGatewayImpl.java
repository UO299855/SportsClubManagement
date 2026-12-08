package clubmanagement.db.tdg.app_user.impl;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.exception.PersistenceException;
import clubmanagement.db.tdg.app_user.AppUserGateway;
import clubmanagement.db.util.PropertiesUtil;

import java.sql.Connection;
import java.util.Properties;

public class AppUserGatewayImpl implements AppUserGateway {

    private static final Properties QUERIES = PropertiesUtil.loadFromFile(
            "src/main/resources/queries/app_user.properties");

    @Override
    public java.util.Optional<AppUserDto> findByUsername(String username, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(AppUserDto.class,
                        QUERIES.getProperty("appUser.findByUsername"), conn, username)
                .stream()
                .findFirst();
    }

    @Override
    public java.util.Optional<AppUserDto> findByEmployeeId(int employeeId, Connection conn)
            throws PersistenceException {
        return AppDatabase.executeQueryPojo(AppUserDto.class,
                        QUERIES.getProperty("appUser.findByEmployeeId"), conn, employeeId)
                .stream()
                .findFirst();
    }

    @Override
    public java.util.Optional<AuthUserDto> findAuthenticationByUsername(
            String username, Connection conn) throws PersistenceException {
        return AppDatabase.executeQueryPojo(AuthUserDto.class,
                        QUERIES.getProperty("appUser.findAuthenticationByUsername"), conn, username)
                .stream()
                .findFirst();
    }

    @Override
    public int insert(AppUserDto user, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("appUser.insert"), conn,
                user.username(), user.passwordHash(), user.employeeId(), user.memberId());
    }

    @Override
    public boolean update(AppUserDto user, Connection conn) throws PersistenceException {
        return AppDatabase.executeUpdate(QUERIES.getProperty("appUser.update"), conn,
                user.username(), user.passwordHash(), user.id()) > 0;
    }
}
