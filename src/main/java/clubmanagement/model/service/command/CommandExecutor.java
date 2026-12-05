package clubmanagement.model.service.command;

import clubmanagement.db.AppDatabase;
import clubmanagement.db.exception.AppDbSetupException;
import clubmanagement.db.exception.PersistenceException;
import clubmanagement.model.BusinessException;

import java.sql.Connection;
import java.sql.SQLException;

public class CommandExecutor {

    public static <T> T execute(Command<T> command) {
        try (Connection conn = new AppDatabase().getConnection()) {
            try {
                T result = command.execute(conn);
                conn.commit();
                return result;
            } catch(PersistenceException e) {
                conn.rollback();
                throw new BusinessException(e);
            } catch(RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AppDbSetupException(e);
        }
    }
}
