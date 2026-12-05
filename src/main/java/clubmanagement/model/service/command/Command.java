package clubmanagement.model.service.command;

import clubmanagement.db.exception.PersistenceException;
import clubmanagement.model.BusinessException;

import java.sql.Connection;

public interface Command<T> {

    T execute(Connection conn) throws PersistenceException, BusinessException;
}
